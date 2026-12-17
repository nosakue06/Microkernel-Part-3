import java.util.Timer;
import java.util.TimerTask;
import java.util.concurrent.Semaphore;

public abstract class UserProcess extends Process  {

    // this controls whether this user process is enabled to run
    private final Semaphore semaphore;

    // holds an emergency message for kernel
    //
    // especially vital if the normal outgoing
    // message queue is full and process needs to reschedule
    private volatile Message forKernel;

    // it's true when this process has used up its quantum
    private volatile boolean quantumExpired;

    // it measures the process's quantum
    private final Timer timer;

    // it's the length of one scheduling quantum
    private static final long QUANTUM = 100;

    protected UserProcess(String name) {

        // let process initialize name, thread,
        // incoming queue, and outgoing queue
        super(name);

        // this starts with 0 permits
        // the kernel will release this when it schedules this process
        this.semaphore = new Semaphore(0);

        // there's no emergency kernel message when
        // process is first created
        this.forKernel = null;

        // the process hasn't used up a quantum yet
        this.quantumExpired = false;

        // true makes this a daemon timer so it doesn't
        // keep the JVM alive by itself
        this.timer = new Timer(true);

        // start only after all the UserProcess fields exist
        startThread();
    }

    // this stops user process until the kernel schedules it again
    protected void acquire() {

        try {

            semaphore.acquire();

        } catch (InterruptedException e) {

            Thread.currentThread().interrupt();
        }
    }

    /*
     * allows this UserProcess to run again
     *
     * kernel will eventually call this when its
     * round-robin scheduler chooses this process
     */
    protected void release() {

        // this is a newly scheduled process receives a fresh quantum
        startQuantumTimer();

        // enable the waiting user process to continue
        semaphore.release();
    }

    /*
     * sends normal message. if the outgoing queue is full,
     * ask kernel to reschedule this process
     */

    @Override
    protected void sendMessage(Message m) {

        /*
         * keep trying until message can be placed
         * into process's outgoing queue
         */

        while (!getOutgoingMessages().writeMessage(m)) {

            /*
             * if writeMessage() returned false,
             * outgoing queue is full.
             *
             * tell kernel that this process needs to be
             * rescheduled because its own outbox is currently
             * full
             */
            Message rescheduleMessage = new Message(
                    0,
                    Kernel.KernelMessageType.reschedule.ordinal(),
                    PCB.ProcessState.OutboxFull
            );

            /*
             * it uses forKernel because normal outgoing queue
             * is exactly what's full right now
             */
            setForKernel(rescheduleMessage);

            /*
             * stop process
             *
             * MessageExchange will eventually remove something from
             * outgoing queue and change this process's PCB back to
             * Runnable
             *
             * kernel can then schedule it again
             */
            acquire();
        }
    }

    /*
     * it receives a normal message. if inbox is empty, ask
     * kernel to reschedule this process
     */

    @Override
    protected Message getMessage() {

        /*
         * keep checking until message becomes available
         */
        while (true) {

            /*
             * try to retrieve message from the incoming queue
             */
            var message =
                    getIncomingMessages().getMessage();

            /*
             * since a message exists, return it
             */
            if (message.isPresent()) {
                return message.get();
            }

            /*
             * no message exists
             *
             * tell kernel that process can't continue
             * because its inbox is empty
             */
            Message rescheduleMessage = new Message(
                    0,
                    Kernel.KernelMessageType.reschedule.ordinal(),
                    PCB.ProcessState.InboxEmpty
            );

            /*
             * it stores the rescheduled request in special
             * forKernel location
             */
            setForKernel(rescheduleMessage);

            /*
             * stop the UserProcess
             *
             * when MessageExchange eventually delivers
             * something to the process's inbox, its PCB
             * will become Runnable
             *
             * kernel can then schedule it again
             */
            acquire();
        }
    }

    // starts fresh quantum
    private void startQuantumTimer() {

        // the newly scheduled process hasn't been used
        // up its time yet
        quantumExpired = false;

        /*
         * it schedules a task that'll run after one quantum
         *
         * timer doesn't forcibly stop UserProcess
         * it only records that quantum has expired
         */
        timer.schedule(new TimerTask() {

            @Override
            public void run() {
                quantumExpired = true;
            }

        }, QUANTUM);
    }

    /*
     * the user programs call cooperate() periodically
     *
     * if quantum hasn't expired, the process simply continues
     * working
     *
     * if quantum has expired, the process asks kernel to reschedule
     * it and then waits
     */
    protected void cooperate() {

        // if quantum hasn't expired yet,
        // there's nothing to do
        if (!quantumExpired) {
            return;
        }

        /*
         * the quantum expired, so we need to voluntarily
         * give up CPU
         *
         * kernel is always going to be PID 0
         *
         * data[0] tells kernel why we are asking it
         * to be rescheduled
         */
        Message rescheduleMessage = new Message(
                0,
                Kernel.KernelMessageType.reschedule.ordinal(),
                PCB.ProcessState.QuantumExpired
        );

        /*
         * it stores reschedule request in the special
         * forKernel location
         *
         * we don't always rely on normal outgoing queue here
         * because it could be full
         */
        setForKernel(rescheduleMessage);

        /*
         * voluntarily stops UserProcess
         *
         * it'll remain here until kernel's scheduler
         * eventually calls release()
         *
         */
        acquire();
    }

    // it returns the emergency kernel message
    protected Message getForKernel() {

        return forKernel;
    }

    // it stores an emergency message for kernel
    protected void setForKernel(Message message) {

        this.forKernel = message;
    }

    // it removes and returns emergency kernel message
    protected Message takeForKernel() {

        Message message = forKernel;

        forKernel = null;

        return message;
    }
}


