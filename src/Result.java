import java.util.ArrayList;
import java.util.List;

public class Result {
    private String algorithmName;
    private List<Process> processes;
    private List<GanttSegment> ganttChart;
    private List<String> queueHistory;

    public Result(String algorithmName, List<Process> processes) {

        this.algorithmName = algorithmName;
        this.processes = new ArrayList<>(processes);

        this.ganttChart = new ArrayList<>();
        this.queueHistory = new ArrayList<>();
    }
    public void addGanttSegment(String label, int startTime, int endTime) {

        if (startTime >= endTime) {
            return;
        }

        if (!ganttChart.isEmpty()) {

            int lastIndex = ganttChart.size() - 1;

            GanttSegment last = ganttChart.get(lastIndex);

            if (last.getLabel().equals(label) &&
                    last.getEndTime() == startTime) {

                ganttChart.set(
                        lastIndex,
                        new GanttSegment(
                                label,
                                last.getStartTime(),
                                endTime
                        )
                );

                return;
            }
        }
        ganttChart.add(
                new GanttSegment(label, startTime, endTime)
        );
    }
    public void addQueueState(String state) {
        queueHistory.add(state);
    }

    public String getAlgorithmName() {
        return algorithmName;
    }

    public List<Process> getProcesses() {
        return processes;
    }

    public List<GanttSegment> getGanttChart() {
        return ganttChart;
    }

    public List<String> getQueueHistory() {
        return queueHistory;
    }

    public void printGanttChart() {
        System.out.println("\n========== " + algorithmName + " Gantt Chart ==========");

        for (GanttSegment segment : ganttChart) {
            int duration = segment.getEndTime() - segment.getStartTime();

            if (segment.getLabel().equals("CS")) {
                System.out.println("Context Switch: " + segment.getStartTime()
                        + " - " + segment.getEndTime()
                        + " (" + duration + " time units)");
            } else {
                System.out.println(segment.getLabel() + " : "
                        + segment.getStartTime() + " - "
                        + segment.getEndTime());
            }
        }
    }
    public void printQueueHistory() {

        System.out.println("\n========== ACS Queue History ==========");

        for (String state : queueHistory) {
            System.out.println(state);
        }
    }

    public static class GanttSegment {
        private String label;
        private int startTime;
        private int endTime;
        public GanttSegment(String label, int startTime, int endTime) {
            this.label = label;
            this.startTime = startTime;
            this.endTime = endTime;
        }
        public String getLabel() {
            return label;
        }
        public int getStartTime() {
            return startTime;
        }
        public int getEndTime() {
            return endTime;
        }
    }
}