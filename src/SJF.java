import java.util.ArrayList;
import java.util.List;

public class SJF {

    public Result run(List<Process> processes, int cs) {


        List<Process> pending = new ArrayList<>();

        for (Process p : processes) {
            Process copy = new Process(p.getPid(), p.getArrivalTime(), p.getBurstTime(),p.getPriority());
            pending.add(copy);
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
        List<Process> readyQueue = new ArrayList<>();
        Result result = new Result("SJF", pending);
        int time = 0;
        int nextArrival = 0;
        int finished = 0;
        Process previousProcess = null;
        while (finished < pending.size()) {
            nextArrival = addArrivedProcesses(
                    pending, readyQueue, nextArrival, time
            );
            Process selected = findShortest(readyQueue);
            if (selected == null) {
                if (nextArrival < pending.size()) {
                    int nextTime =
                            pending.get(nextArrival).getArrivalTime();
                    result.addGanttSegment("IDLE", time, nextTime);
                    time = nextTime;
                    previousProcess = null;
                }
                continue;
            }
            if (previousProcess != null &&
                    previousProcess != selected && cs > 0) {
                int csStart = time;
                time += cs;
                result.addGanttSegment("CS", csStart, time);
                nextArrival = addArrivedProcesses(pending, readyQueue, nextArrival, time);
                selected = findShortest(readyQueue);
            }
            selected.setFirstStartTime(time);

            int startTime = time;

            selected.setRemainingTime(
                    selected.getRemainingTime() - 1
            );

            time++;
            result.addGanttSegment("P" + selected.getPid(), startTime, time);

            if (selected.getRemainingTime() == 0) {

                selected.setCompletionTime(time);

                readyQueue.remove(selected);

                finished++;
            }
            previousProcess = selected;
        }

        return result;
    }

    private int addArrivedProcesses(
            List<Process> pending,
            List<Process> readyQueue,
            int nextArrival,
            int time) {

        while (nextArrival < pending.size() &&
                pending.get(nextArrival).getArrivalTime() <= time) {

            readyQueue.add(pending.get(nextArrival));

            nextArrival++;
        }

        return nextArrival;
    }
    private Process findShortest(List<Process> readyQueue) {

        Process selected = null;

        for (Process p : readyQueue) {

            if (p.getRemainingTime() <= 0) {
                continue;
            }

            if (selected == null ||
                    p.getRemainingTime() < selected.getRemainingTime()) {

                selected = p;
            }
        }

        return selected;
    }
}