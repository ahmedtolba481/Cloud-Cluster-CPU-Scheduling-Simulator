import java.util.ArrayList;
import java.util.List;
import java.util.LinkedList;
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
        if (quantum <= 0 || contextSwitchTime < 0) {
            throw new IllegalArgumentException("Invalid quantum or context switch.");
        }
        this.quantum = quantum;
        this.contextSwitchTime = contextSwitchTime;
        this.tier3 = new Tier3(AGING_INTERVAL);
        this.tier1 = new Tier1(tier1Queue);
        this.tier2 = new Tier2(tier2Queue, tier3);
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

    public Result run(List<Process> processes) {
        tier1Queue.clear();
        tier2Queue.clear();
        queueHistory.clear();

        List<Process> pending = new ArrayList<>();

        for (Process p : processes) {
            pending.add(new Process(p.getPid(), p.getArrivalTime(),
                    p.getBurstTime(), p.getPriority()));
        }

        for (int i = 0; i < pending.size(); i++) {
            for (int j = 0; j < pending.size() - 1; j++) {
                if (pending.get(j).getArrivalTime() >
                        pending.get(j + 1).getArrivalTime()) {
                    Process temp = pending.get(j);
                    pending.set(j, pending.get(j + 1));
                    pending.set(j + 1, temp);
                }
            }
        }

        Result result = new Result("ACS", pending);

        int time = 0;
        int nextArrival = 0;
        int finished = 0;
        Process previous = null;

        nextArrival = addArrivedProcesses(pending, nextArrival, time);
        saveSnapshot(time, result, "Start");

        while (finished < pending.size()) {
            if (!tier1.hasProcesses() && !tier2.hasProcesses()) {
                if (nextArrival < pending.size()) {
                    int startTime = time;
                    time++;
                    result.addGanttSegment("IDLE", startTime, time);
                    nextArrival = addArrivedProcesses(pending, nextArrival, time);
                    saveSnapshot(time, result, "IDLE");
                    previous = null;
                }
                continue;
            }

            Process selected = getNextProcess(time);

            if (previous != null && previous != selected && contextSwitchTime > 0) {
                int csStart = time;

                for (int i = 0; i < contextSwitchTime; i++) {
                    time++;
                    nextArrival = addArrivedProcesses(pending, nextArrival, time);
                    result.addGanttSegment("CS", time - 1, time);
                    saveSnapshot(time, result, "CS");
                }

                selected = getNextProcess(time);
            }

            if (tier1.hasProcesses()) {
                Process current = tier1Queue.poll();
                current.setFirstStartTime(time);

                int timeSlice = Math.min(quantum, current.getRemainingTime());

                for (int step = 0; step < timeSlice; step++) {
                    int startTime = time;

                    current.setRemainingTime(current.getRemainingTime() - 1);
                    time++;

                    result.addGanttSegment("P" + current.getPid(), startTime, time);

                    nextArrival = addArrivedProcesses(pending, nextArrival, time);

                    if (current.getRemainingTime() == 0) {
                        current.setCompletionTime(time);
                        finished++;
                    } else if (step == timeSlice - 1) {
                        current.setTier(2);
                        current.setTier2EntryTime(time);
                        tier2Queue.add(current);
                    }

                    saveSnapshot(time, result, "P" + current.getPid());
                }

                previous = current;

            } else {
                Process current = tier2.selectNext(time);

                tier2Queue.remove(current);
                current.setFirstStartTime(time);

                while (current.getRemainingTime() > 0) {
                    int startTime = time;

                    current.setRemainingTime(current.getRemainingTime() - 1);
                    time++;

                    result.addGanttSegment("P" + current.getPid(), startTime, time);

                    nextArrival = addArrivedProcesses(pending, nextArrival, time);

                    if (current.getRemainingTime() == 0) {
                        current.setCompletionTime(time);
                        finished++;
                    }

                    saveSnapshot(time, result, "P" + current.getPid());
                }

                previous = current;
            }
        }

        return result;
    }

    private int addArrivedProcesses(List<Process> pending, int nextArrival, int time) {
        while (nextArrival < pending.size() &&
                pending.get(nextArrival).getArrivalTime() <= time) {
            addProcess(pending.get(nextArrival));
            nextArrival++;
        }
        return nextArrival;
    }

    private Process getNextProcess(int time) {
        if (tier1.hasProcesses()) {
            return tier1Queue.peek();
        }
        return tier2.selectNext(time);
    }

    private void saveSnapshot(int time, Result result, String running) {
        String state = snapshot(time, running);
        queueHistory.add(state);
        result.addQueueState(state);
    }

    private String snapshot(int time, String running) {
        StringBuilder sb = new StringBuilder();
        sb.append("\nTime: ").append(time);
        sb.append(" | Running: ").append(running);
        sb.append("\nTier 1: [");

        boolean first = true;

        for (Process p : tier1Queue) {
            if (!first) sb.append(", ");
            sb.append("P").append(p.getPid())
                    .append(" (remaining: ").append(p.getRemainingTime())
                    .append(", Priority: ").append(p.getPriority()).append(")");
            first = false;
        }

        if (tier1Queue.isEmpty()) sb.append("Empty");

        sb.append("]\nTier 2: [");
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

    public static class Tier1 {
        private final Queue<Process> tier1Queue;

        public Tier1(Queue<Process> tier1Queue) {
            this.tier1Queue = tier1Queue;
        }

        public void addProcess(Process p) {
            p.setTier(1);
            tier1Queue.add(p);
        }

        public boolean hasProcesses() {
            return !tier1Queue.isEmpty();
        }
    }

    public static class Tier2 {
        private final List<Process> tier2Queue;
        private final Tier3 tier3;

        public Tier2(List<Process> tier2Queue, Tier3 tier3) {
            this.tier2Queue = tier2Queue;
            this.tier3 = tier3;
        }

        public boolean hasProcesses() {
            return !tier2Queue.isEmpty();
        }

        public Process selectNext(int currentTime) {
            if (tier2Queue.isEmpty()) return null;

            tier3.applyAging(tier2Queue, currentTime);
            Process best = null;

            for (Process p : tier2Queue) {
                if (best == null ||
                        p.getEffectivePriority() < best.getEffectivePriority() ||
                        (p.getEffectivePriority() == best.getEffectivePriority() &&
                                p.getTier2EntryTime() < best.getTier2EntryTime())) {
                    best = p;
                }
            }

            return best;
        }
    }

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