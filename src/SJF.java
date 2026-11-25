
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;

public class SJF {

    public Result run(List<Process> processes, int cs) {
        List<Process> pending = new ArrayList<>();

        for (Process p : processes) {

            Process copy = new Process(
                p.getPid(),
                p.getArrivalTime(),
                p.getBurstTime(),
                p.getPriority()
            );

            pending.add(copy);
        }

        pending.sort(
            Comparator.comparingInt(Process::getArrivalTime)
        );

        List<Process> readyQueue = new ArrayList<>();

        int time = 0;
        int nextArrival = 0;
        int finished = 0;

        Process previousProcess = null;

        List<Result.GanttSegment> ganttChart = new ArrayList<>();

        while (finished < pending.size()) {
            while (
                nextArrival < pending.size() &&
                pending.get(nextArrival).getArrivalTime() <= time
            ) {
                readyQueue.add(pending.get(nextArrival));
                nextArrival++;
            }
            
            Process selected = selectShortest(readyQueue);

            if (selected == null) {

                if (nextArrival < pending.size()) {

                    int nextTime =
                        pending.get(nextArrival).getArrivalTime();

                    addSegment(
                        ganttChart,
                        "IDLE",
                        time,
                        nextTime
                    );

                    time = nextTime;
                    previousProcess = null;
                }

                continue;
            }

            if (
                previousProcess != null &&
                previousProcess != selected &&
                cs > 0
            ) {

                int csStart = time;

                time += cs;

                addSegment(
                    ganttChart,
                    "CS",
                    csStart,
                    time
                );

                while (
                    nextArrival < pending.size() &&
                    pending.get(nextArrival).getArrivalTime() <= time
                ) {
                    readyQueue.add(pending.get(nextArrival));
                    nextArrival++;
                }

                selected = selectShortest(readyQueue);
            }

            selected.setFirstStartTime(time);

            int executionStart = time;

            selected.setRemainingTime(
                selected.getRemainingTime() - 1
            );

            time++;

            addSegment(
                ganttChart,
                "P" + selected.getPid(),
                executionStart,
                time
            );

            if (selected.getRemainingTime() == 0) {

                selected.setCompletionTime(time);

                readyQueue.remove(selected);

                finished++;
            }

            previousProcess = selected;
        }

        return new Result(pending, ganttChart);
    }

    private Process selectShortest(List<Process> readyQueue) {

        Process selected = null;

        for (Process p : readyQueue) {

            if (p.getRemainingTime() <= 0) {
                continue;
            }

            if (
                selected == null ||
                p.getRemainingTime() < selected.getRemainingTime()
            ) {
                selected = p;
            }
        }

        return selected;
    }

    private void addSegment(
        List<Result.GanttSegment> ganttChart,
        String label,
        int startTime,
        int endTime
    ) {

        if (startTime == endTime) {
            return;
        }

        if (!ganttChart.isEmpty()) {

            int lastIndex = ganttChart.size() - 1;

            Result.GanttSegment last =
                ganttChart.get(lastIndex);

            if (
                last.getLabel().equals(label) &&
                last.getEndTime() == startTime
            ) {

                ganttChart.set(
                    lastIndex,
                    new Result.GanttSegment(
                        label,
                        last.getStartTime(),
                        endTime
                    )
                );

                return;
            }
        }

        ganttChart.add(
            new Result.GanttSegment(
                label,
                startTime,
                endTime
            )
        );
    }
}
