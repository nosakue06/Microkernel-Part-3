import java.util.LinkedList;

public class PCB {

    // describes why process can or cannot currently run
    public enum ProcessState {
        Runnable,
        Running,
        InboxEmpty,
        OutboxFull,
        QuantumExpired
    }

    // it keeps track of the next available process ID (PID)
    // it starts at 0, the first PCB created receives PID 0
    private static int nextPid = 0;

    // the unique ID that is assigned to this process
    private final int pid;

    // the actual process that this PCB represents
    private final Process process;

    // this keeps track of current scheduling state
    private ProcessState processState;

    // it stores messages that couldn't immediately be delivered
    // because the process's incoming message queue is already full
    private final LinkedList<Message> messageBacklog;

    public PCB(Process process) {

        // this stores the process associated with this PCB
        this.process = process;

        // it gives the process the next available PID,
        // then it increases nextPid for the next process
        this.pid = nextPid++;

        // a newly created process is initially available for it
        // to be scheduled
        this.processState = ProcessState.Runnable;

        // it starts with an empty backlog of undelivered messages
        this.messageBacklog = new LinkedList<>();
    }

    // it returns this process's unique PID
    public int getPid() {
        return pid;
    }

    // it returns the process associated with the PCB
    public Process getProcess() {
        return process;
    }

    // returns current scheduling state
    public ProcessState getProcessState() {
        return processState;
    }

    // it changes current scheduling state
    public void setProcessState(ProcessState processState) {
        this.processState = processState;
    }

    // it returns the list of messages waiting to be delivered
    public LinkedList<Message> getMessageBacklog() {
        return messageBacklog;
    }
}
