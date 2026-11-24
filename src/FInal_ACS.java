import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedList;
import java.util.List;
import java.util.Queue;

public class ACS {
    private static final int AGING_INTERVAL = 4;
    private final int quantum;
    private final int contextSwitchTime;
    private final Queue<Process> tier1Queue = new LinkedList<>();
    private final List<Process> tier2Queue = new ArrayList<>();
    private final List<String> queueHistory = new ArrayList<>();
    private final Tier1 tier1;
    private final Tier2 tier2;
    private final Tier3 tier3;

    public ACS(int quantum, int contextSwitchTime) {
        this.quantum = quantum;
        this.contextSwitchTime = contextSwitchTime;
        this.tier3 = new Tier3(AGING_INTERVAL);
        this.tier1 = new Tier1(quantum, contextSwitchTime, tier1Queue, tier2Queue);
        this.tier2 = new Tier2(contextSwitchTime, tier2Queue, tier3);
    }

    public void addProcess(Process p) {
        tier1.addProcess(p);
    }
    public Tier1 getTier1() { return tier1; }
    public Tier2 getTier2() { return tier2; }
    public Tier3 getTier3() { return tier3; }
    public Queue<Process> getTier1Queue() { return tier1Queue; }
    public List<Process> getTier2Queue() { return tier2Queue; }
    public List<String> getQueueHistory() { return queueHistory; }


    public void run(List<Process> processes) {
        List<Process> pending = new ArrayList<>(processes);
        pending.sort(Comparator.comparingInt(Process::getArrivalTime));

        int time = 0;
        int nextArrival = 0;
        int finished = 0;
        Process previous = null;

        while (finished < pending.size()) {
          
            while (nextArrival < pending.size()&& pending.get(nextArrival).getArrivalTime() <= time) {
                addProcess(pending.get(nextArrival++));
            }

            if (tier1.hasProcesses()) {
                queueHistory.add(snapshot(time));
                Process next = tier1Queue.peek();
                time = tier1.executeNext(time, previous);
                previous = next;
                if (next.getRemainingTime() == 0) finished++;

            } else if (tier2.hasProcesses()) {
                queueHistory.add(snapshot(time));
                Process next = tier2.selectNext(time);
                time = tier2.executeNext(time, previous); 
                previous = next;
                finished++;

            } else {
                time = pending.get(nextArrival).getArrivalTime();
            }
        }
        queueHistory.add(snapshot(time));
    }

    private String snapshot(int time) {
        StringBuilder sb = new StringBuilder("T=" + time + "\n  Tier 1: [");
        boolean first = true;
        for (Process p : tier1Queue) {
            if (!first) sb.append(", ");
            sb.append("P").append(p.getPid())
              .append(" (remaining: ").append(p.getRemainingTime())
              .append(", Priority: ").append(p.getPriority()).append(")");
            first = false;
        }
        if (tier1Queue.isEmpty()) sb.append("Empty");
        sb.append("]\n  Tier 2: [");

        tier3.applyAging(tier2Queue, time);  
        first = true;
        for (Process p : tier2Queue) {
            if (!first) sb.append(", ");
            sb.append("P").append(p.getPid())
              .append(" (remaining: ").append(p.getRemainingTime())
              .append(", Priority: ").append(p.getEffectivePriority()).append(")");
            first = false;
        }
        if (tier2Queue.isEmpty()) sb.append("Empty");
        sb.append("]");
        return sb.toString();
    }

  
    // Tier 1: Round Robin 

    public static class Tier1 {
        private final int quantum;
        private final int contextSwitchTime;
        private final Queue<Process> tier1Queue;
        private final List<Process> tier2Queue;

        public Tier1(int quantum, int contextSwitchTime, Queue<Process> tier1Queue, List<Process> tier2Queue) {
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

    // Tier 2: Non-preemptive Priority
  
    public static class Tier2 {
        private final int contextSwitchTime;
        private final List<Process> tier2Queue;
        private final Tier3 tier3;

        public Tier2(int contextSwitchTime, List<Process> tier2Queue, Tier3 tier3) {
            this.contextSwitchTime = contextSwitchTime;
            this.tier2Queue = tier2Queue;
            this.tier3 = tier3;
        }

        public boolean hasProcesses() {
            return !tier2Queue.isEmpty();
        }

        
        public Process selectNext(int currentTime) {
            if (tier2Queue.isEmpty()) {
                return null;
            }

            tier3.applyAging(tier2Queue, currentTime);

            Process best = null;
            for (Process p : tier2Queue) {
                if (best == null|| p.getEffectivePriority() < best.getEffectivePriority()
                        || (p.getEffectivePriority() == best.getEffectivePriority()
                            && p.getTier2EntryTime() < best.getTier2EntryTime())) {
                    best = p;
                }
            }
            return best;
        }

        
        public int executeNext(int currentTime, Process previousProcess) {
            Process current = selectNext(currentTime);
            if (current == null) {
                return currentTime;
            }

            tier2Queue.remove(current);

            if (previousProcess != null && previousProcess != current && contextSwitchTime > 0) {
                currentTime += contextSwitchTime;
            }

            current.setFirstStartTime(currentTime); 

            currentTime += current.getRemainingTime();
            current.setRemainingTime(0);
            current.setCompletionTime(currentTime);

            return currentTime;
        }
    }

    // Tier 3: Aging
   
    
    public static class Tier3 {
        private final int agingInterval;

        public Tier3(int agingInterval) {
            this.agingInterval = agingInterval;
        }

        public int computeEffectivePriority(Process p, int currentTime) {
            int waited = Math.max(0, currentTime - p.getTier2EntryTime());
            return p.getPriority() - (waited / agingInterval); 
        }

        public void applyAging(List<Process> tier2Queue, int currentTime) {
            for (Process p : tier2Queue) {
                p.setEffectivePriority(computeEffectivePriority(p, currentTime));
            }
        }
    }
}
