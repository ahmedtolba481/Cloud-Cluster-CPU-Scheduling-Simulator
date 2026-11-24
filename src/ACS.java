import java.util.ArrayList;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class ACS {
    private final int quantum;
    private final int contextSwitchTime;

    private final Queue<Process> tier1Queue = new LinkedList<>();
    private final List<Process> tier2Queue = new ArrayList<>();
    private final Tier1 tier1;

    public ACS(int quantum, int contextSwitchTime) {
        this.quantum = quantum;
        this.contextSwitchTime = contextSwitchTime;
        this.tier1 = new Tier1(quantum, contextSwitchTime, tier1Queue, tier2Queue);
    }

    public void addProcess(Process p) {
        tier1.addProcess(p);
    }

    public Tier1 getTier1() {
        return tier1;
    }

    public Queue<Process> getTier1Queue() {
        return tier1Queue;
    }

    public List<Process> getTier2Queue() {
        return tier2Queue;
    }

    // Tier 1: Initial State - Round Robin & Demotion to Tier 2

    public static class Tier1 {
        private final int quantum;
        private final int contextSwitchTime;
        private final Queue<Process> tier1Queue;
        private final List<Process> tier2Queue;

        public Tier1(int quantum, int contextSwitchTime,
                     Queue<Process> tier1Queue, List<Process> tier2Queue) {
            this.quantum = quantum;
            this.contextSwitchTime = contextSwitchTime;
            this.tier1Queue = tier1Queue;
            this.tier2Queue = tier2Queue;
        }

        public void addProcess(Process p) {
            p.setTier(1);
            tier1Queue.add(p);
        }

        public boolean hasProcesses() {
            return !tier1Queue.isEmpty();
        }

        public int executeNext(int currentTime, Process previousProcess) {
            if (tier1Queue.isEmpty()) {
                return currentTime;
            }

            Process current = tier1Queue.poll();

            if (previousProcess != null && previousProcess != current && contextSwitchTime > 0) {
                currentTime += contextSwitchTime;
            }

            current.setFirstStartTime(currentTime);

            int timeSlice = Math.min(quantum, current.getRemainingTime());
            for (int step = 0; step < timeSlice; step++) {
                current.setRemainingTime(current.getRemainingTime() - 1);
                currentTime++;
            }

            if (current.getRemainingTime() == 0) {
                current.setCompletionTime(currentTime);
            } else if (timeSlice == quantum) {
                current.setTier(2);
                current.setTier2EntryTime(currentTime);
                tier2Queue.add(current);
            } else {
                current.setTier(1);
                tier1Queue.add(current);
            }

            return currentTime;
        }
    }

   
}