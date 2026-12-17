public class Kernel extends Process {

    /* these are the types of requests that can be sent to kernel
     *
     * ordinal() gives each enum value an integer:
     *
     * createProcess = 0
     * locate        = 1
     * reschedule    = 2
     * exit          = 3
     */
    public enum KernelMessageType {
        createProcess,
        locate,
        reschedule,
        exit
    }

    // MessageExchange is responsible for moving messages
    // between all of these registered processes
    private final MessageExchange messageExchange;

    /*
     * it remembers where the previous round-robin
     * scheduling search ended
     *
     * prevents every search from starting from
     * the beginning of PCB array
     */
    private int lastScheduledIndex;


    public Kernel(Process[] startingProcesses) {

        // create/start kernel process
        super("Kernel");

        /*
         * this is to create Kernel's PCB first
         *
         * PCB.nextPid starts at 0, so the first PCB created
         * receives PID 0
         */
        PCB kernelPCB = new PCB(this);

        /*
         * this creates the MessageExchange that'll handle
         * communication between those processes
         */
        this.messageExchange =
                new MessageExchange();

        /*
         * this registers the kernel with MessageExchange
         *
         * this is vital because other processes send
         * messages to PID 0 when they want the kernel
         */
        messageExchange.addPCB(kernelPCB);



        /*
         * it creates a PCB for every process that should
         * already exist when the operating system starts
         */
        for (Process process : startingProcesses) {

            PCB pcb = new PCB(process);

            // it registers that PCB so MessageExchange
            // knows about the process
            messageExchange.addPCB(pcb);
        }

        /*
         * it starts the round-robin search position
         * at -1
         */
        this.lastScheduledIndex = -1;

        /*
         * the kernel is now completely initialized,
         * so its java thread can safely begin
         */
        startThread();

        /*
         * it starts first UserProcess
         *
         * all UserProcesses begin blocked at acquire(),
         * so scheduler must release first Runnable process
         */
        scheduleNextProcess();
    }

    /*
     * this finds next Runnable UserProcess using
     * round-robin scheduling
     */
    private void scheduleNextProcess() {

        int size =
                messageExchange.getPCBArrayLength();

    /*
     * it looks for a normal Runnable UserProcess
     * that has actual work to perform
     */
     PCB idlePCB = null;
     int idleIndex = -1;

    /*
     * it checks at most every position once.
     *
     * offset begins at 1 because we want to continue after
     * previous scheduled position
     */
     for (int offset = 1;
          offset <= size;
          offset++) {

         /*
          * % size causes search to wrap around when it reaches
          * the end of PCB array
          */
         int index =
                 (lastScheduledIndex + offset) % size;

         PCB pcb =
                 messageExchange.getPCBAt(index);

         // that ignores empty PCB positions
         if (pcb == null) {
             continue;
         }

         /*
          * the kernel and MessageExchange are processes, but they
          * shouldn't participate in user-process scheduling
          */
         if (!(pcb.getProcess() instanceof UserProcess)) {
             continue;
         }


         /*
          * only Runnable process can be scheduled
          */
         if (pcb.getProcessState()
                 != PCB.ProcessState.Runnable) {

             continue;
         }

         /*
          * Idle should only run if there's no other
          * Runnable UserProcesses
          */
         if (pcb.getProcess() instanceof Idle) {

             idlePCB = pcb;
             idleIndex = index;

             continue;
         }

         /*
          * found next process
          *
          * its array position so next scheduling search continues
          * after that process
          */
         lastScheduledIndex = index;

         /*
          * mark it Running before releasing that. this
          * prevents another scheduler call from releasing
          * same process again while it's already executing
          */
         pcb.setProcessState(
                 PCB.ProcessState.Running
         );

         UserProcess userProcess =
                 (UserProcess) pcb.getProcess();

         /*
          * enable selected UserProcess to run
          *
          * release() beings its new quantum
          */
         userProcess.release();

         // only schedule one UserProcess
         return;
     }

     /*
      * if no normal Runnable UserProcess was found,
      * schedule Idle as fallback
      */
      if (idlePCB != null) {

          lastScheduledIndex = idleIndex;

          /*
           * Idle is now executing too, so it should also
           * be marked Running
           */
          idlePCB.setProcessState(
                  PCB.ProcessState.Running
          );

          UserProcess idleProcess =
                  (UserProcess) idlePCB.getProcess();

          idleProcess.release();
      }
}

    @Override
    public void run() {

        // kernel continuously waits for requests
        while (true) {

            /*
             * it waits until another process sends a message
             * to the kernel
             */
            Message message = getMessage();

            // if thread was interrupted and no message was
            // returned, start loop again
            if (message == null) {
                continue;
            }

            /*
             * the message.getWhat() contains an integer
             *
             * it converts that integer back into one of
             * their KernelMessageType enum values
             */
            int messageTypeNumber =
                    message.getWhat();

            /*
             * to make sure the number is actually a valid
             * KernelMessageType before using it
             */
            if (messageTypeNumber < 0 ||
                    messageTypeNumber
                            >= KernelMessageType.values().length) {

                continue;
            }

            KernelMessageType messageType =
                    KernelMessageType.values()
                            [messageTypeNumber];

            /*
             * it decides what the kernel should do
             * based on the type of request
             */
            switch (messageType) {

                case createProcess:

                    /*
                     * process object that should be created
                     * is stored inside data[0]
                     */
                    Process newProcess =
                            (Process) message.getData()[0];

                    /*
                     * it gives the process its own PCB and therefore
                     * its own PID
                     */
                    PCB newPCB =
                            new PCB(newProcess);

                    /*
                     * it registers it with MessageExchange so that
                     * it can both send and receive messages
                     */
                    messageExchange.addPCB(newPCB);

                    break;


                case locate:

                    /*
                     * the data[0] contains the name of the process
                     * that the sender wants to locate
                     *
                     * example:
                     * "Console"
                     */
                    String processName =
                            (String) message.getData()[0];

                    /*
                     * it asks MessageExchange to find the PCB
                     * that belongs to that process name
                     */
                    PCB foundPCB =
                            messageExchange
                                    .findPCBByProcessName(
                                            processName
                                    );

                    /*
                     * it uses -1 if no process with that name exists
                     */
                    int foundPid = -1;

                    if (foundPCB != null) {
                        foundPid =
                                foundPCB.getPid();
                    }

                    /*
                     * it sends the PID back to the process
                     * that originally requested the lookup
                     *
                     * targetPid = original sender
                     * what      = locate
                     * data      = PID that was found
                     */
                    Message response =
                            new Message(
                                    message.getSenderPid(),
                                    KernelMessageType
                                            .locate
                                            .ordinal(),
                                    foundPid
                            );

                    sendMessage(response);

                    break;

                case reschedule:

                    /*
                     * find PCB belonging to UserProcess
                     * asking to stop
                     */
                    PCB reschedulingPCB =
                            messageExchange.findPCBByPid(
                                    message.getSenderPid()
                            );

                    if (reschedulingPCB != null) {

                        /*
                         * data[0] tells kernel why process is yielding
                         *
                         * examples include: QuantumExpired, InboxEmpty,
                         * OutboxFull
                         */
                        PCB.ProcessState reason =
                                (PCB.ProcessState)
                                        message.getData()[0];

                        /*
                         * handles reason for giving up CPU
                         */
                        switch (reason) {

                            case QuantumExpired:

                                /*
                                 * process used its quantum. it isn't
                                 * blocked on anything, so put it back
                                 * into Runnable pool
                                 */
                                reschedulingPCB.setProcessState(
                                        PCB.ProcessState.Runnable
                                );

                                break;

                            case InboxEmpty:

                                /*
                                 * process needs a message before
                                 * it can continue. MessageExchange
                                 * will change it back to Runnable
                                 * when message arrives
                                 */
                                if(reschedulingPCB
                                       .getProcess()
                                       .getIncomingMessages()
                                        .isEmpty()) {

                                    /*
                                     * inbox really still empty. process must remain
                                     * blocked until MessageExchange delivers something
                                     */
                                    reschedulingPCB.setProcessState(
                                            PCB.ProcessState.InboxEmpty
                                    );
                                } else {

                                    /*
                                     * a message arrived after process requested
                                     * rescheduling. can run again instead of becoming
                                     * stuck in InboxEmpty.
                                     */
                                    reschedulingPCB.setProcessState(
                                            PCB.ProcessState.Runnable
                                    );
                                }

                                break;

                            case OutboxFull:

                                /*
                                 * process needs space in its outgoing
                                 * queue before it can continue. MessageExchange
                                 * will chance it back to Runnable after removing
                                 * message
                                 */
                                reschedulingPCB.setProcessState(
                                        PCB.ProcessState.OutboxFull
                                );

                                break;

                            default:

                                /*
                                 * running and runnable aren't reasons for
                                 * requesting reschedule
                                 */
                                break;
                        }
                    }

                    /*
                     * exiting process is gone, so schedule another
                     * Runnable UserProcess
                     */

                    scheduleNextProcess();

                    break;

                case exit:

                    /*
                     * get PID of the process that requested
                     * to exit
                     */
                    int exitingPid =
                            message.getSenderPid();

                    /*
                     * searches PCB array for process that owns this PID
                     */
                    for (int i = 0;
                         i < messageExchange.getPCBArrayLength();
                         i++) {

                        PCB pcb =
                                messageExchange.getPCBAt(i);

                        /*
                         * if PCB belongs to exiting process, remove it
                         * from system
                         */
                        if (pcb != null &&
                                pcb.getPid() == exitingPid) {

                            /*
                             * process has finished executing
                             *
                             * its normal outgoing queue has already
                             * been drained by MessageExchange before
                             * exit request reaches Kernel
                             */

                            messageExchange.removePCBAt(i);

                            break;

                        }

                    }

                    scheduleNextProcess();

                    break;

            }
        }
    }
}
