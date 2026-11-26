package gui;

import scheduler.ACS;
import scheduler.SJF;
import scheduler.Result;
import scheduler.Process;
import scheduler.Metrics;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Runs SJF / ACS on a list of input rows and turns the raw Result into plain
 * values that the GUI can draw. The scheduling logic itself stays in SJF and ACS.
 */
public class Engine {

    /** One input row: arrival, burst, priority. */
    public static class Input {
        public final int arrival, burst, priority;

        public Input(int arrival, int burst, int priority) {
            this.arrival = arrival;
            this.burst = burst;
            this.priority = priority;
        }
    }

    /** A process shown in a queue at one moment. */
    public static class Chip {
        public final int pid, remaining, priority;

        Chip(int pid, int remaining, int priority) {
            this.pid = pid;
            this.remaining = remaining;
            this.priority = priority;
        }
    }

    /** Queue picture of ACS at one time unit. */
    public static class QueueState {
        public int time;
        public String running = "";
        public final List<Chip> tier1 = new ArrayList<>();
        public final List<Chip> tier2 = new ArrayList<>();
    }

    /** One finished process row. */
    public static class Row {
        public int pid, arrival, burst, priority, completion, tat, wt, rt;
    }

    /** Everything the GUI needs about one algorithm run. */
    public static class Run {
        public String name;
        public final List<Row> rows = new ArrayList<>();
        public final List<Result.GanttSegment> gantt = new ArrayList<>();
        public final List<QueueState> states = new ArrayList<>();
        public double avgWT, avgTAT, avgRT, utilization;
        public int endTime, csCount, csTime, idleTime;
    }

    private static List<Process> toProcesses(List<Input> in) {
        List<Process> list = new ArrayList<>();
        for (int i = 0; i < in.size(); i++) {
            Input r = in.get(i);
            list.add(new Process(i + 1, r.arrival, r.burst, r.priority));
        }
        return list;
    }

    public static Run runSjf(List<Input> in, int cs) {
        Result result = new SJF().run(toProcesses(in), cs);
        return build("Preemptive SJF", result);
    }

    public static Run runAcs(List<Input> in, int q, int cs) {
        Result result = new ACS(q, cs).run(toProcesses(in));
        return build("ACS", result);
    }

    private static Run build(String name, Result result) {
        Run run = new Run();
        run.name = name;
        double wt = 0, tat = 0, rt = 0;
        int busy = 0;
        for (Process p : result.getProcesses()) {
            Row r = new Row();
            r.pid = p.getPid();
            r.arrival = p.getArrivalTime();
            r.burst = p.getBurstTime();
            r.priority = p.getPriority();
            r.completion = p.getCompletionTime();
            r.tat = Metrics.calculateTAT(p);
            r.wt = Metrics.calculateWT(p);
            r.rt = Metrics.calculateRT(p);
            wt += r.wt;
            tat += r.tat;
            rt += r.rt;
            busy += r.burst;
            run.rows.add(r);
        }
        int n = Math.max(1, run.rows.size());
        run.avgWT = wt / n;
        run.avgTAT = tat / n;
        run.avgRT = rt / n;
        run.gantt.addAll(result.getGanttChart());
        for (Result.GanttSegment s : run.gantt) {
            int len = s.getEndTime() - s.getStartTime();
            if (s.getLabel().equals("CS")) {
                run.csCount++;
                run.csTime += len;
            } else if (s.getLabel().equals("IDLE")) {
                run.idleTime += len;
            }
            run.endTime = Math.max(run.endTime, s.getEndTime());
        }
        run.utilization = run.endTime == 0 ? 0 : 100.0 * busy / run.endTime;
        for (String state : result.getQueueHistory()) {
            run.states.add(parseState(state));
        }
        return run;
    }

    private static final Pattern HEAD = Pattern.compile("Time:\\s*(\\d+)\\s*\\|\\s*Running:\\s*(.*)");
    private static final Pattern CHIP =
            Pattern.compile("P(\\d+)\\s*\\(remaining:\\s*(\\d+),\\s*Priority:\\s*(-?\\d+)\\)");

    private static QueueState parseState(String text) {
        QueueState s = new QueueState();
        for (String raw : text.split("\\R")) {
            String line = raw.trim();
            Matcher m = HEAD.matcher(line);
            if (m.matches()) {
                s.time = Integer.parseInt(m.group(1));
                s.running = m.group(2).trim();
            } else if (line.startsWith("Tier 1:")) {
                fill(s.tier1, line);
            } else if (line.startsWith("Tier 2:")) {
                fill(s.tier2, line);
            }
        }
        return s;
    }

    private static void fill(List<Chip> target, String line) {
        Matcher m = CHIP.matcher(line);
        while (m.find()) {
            target.add(new Chip(Integer.parseInt(m.group(1)),
                    Integer.parseInt(m.group(2)), Integer.parseInt(m.group(3))));
        }
    }
}
