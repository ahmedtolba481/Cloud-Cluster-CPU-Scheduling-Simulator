import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Platform;
import javafx.beans.property.DoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * Live view of one algorithm run: process tokens move between lanes
 * (not arrived, queues, CPU, finished) while an event log fills in.
 * Everything is derived from the finished Result and the shared playback time.
 */
public class LiveBoard extends VBox {

    private static final double TOKEN_W = 74;
    private static final double TOKEN_H = 46;
    private static final double BOARD_H = 270;
    private static final double HEAD_H = 34;

    private final Engine.Run run;
    private final boolean acs;
    private final String[] lanes;
    private final int cpuLane, doneLane;
    private final Pane board = new Pane();
    private final Map<Integer, Token> tokens = new HashMap<>();
    private final Label cpuNote = new Label();
    private final Label[] statValues = new Label[5];
    private final VBox logBox = new VBox(4);
    private final ScrollPane logScroll = new ScrollPane(logBox);
    private final List<Event> events = new ArrayList<>();
    private int logShown = 0;
    private int lastUnit = Integer.MIN_VALUE;
    private double lastWidth = -1;

    private static class Event {
        final int time;
        final String text;
        final Color color;

        Event(int time, String text, Color color) {
            this.time = time;
            this.text = text;
            this.color = color;
        }
    }

    private static class Token {
        final StackPane node;
        final Rectangle fill;
        final Label remaining;
        final Label detail;
        final double fullBar = TOKEN_W - 16;
        int lane = -2;
        int slot = -1;

        Token(StackPane node, Rectangle fill, Label remaining, Label detail) {
            this.node = node;
            this.fill = fill;
            this.remaining = remaining;
            this.detail = detail;
        }
    }

    public LiveBoard(Engine.Run run, DoubleProperty time) {
        this.run = run;
        this.acs = run.name.startsWith("ACS");
        if (acs) {
            lanes = new String[]{"NOT ARRIVED", "TIER 1  RR", "TIER 2  PRIORITY", "CPU", "FINISHED"};
            cpuLane = 3;
            doneLane = 4;
        } else {
            lanes = new String[]{"NOT ARRIVED", "READY  SHORTEST FIRST", "CPU", "FINISHED"};
            cpuLane = 2;
            doneLane = 3;
        }
        setSpacing(14);
        getStyleClass().add("panel");
        setPadding(new Insets(20));

        Label title = new Label((acs ? "ACS" : "Preemptive SJF") + " live view");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Tokens move between stages as the playhead advances.");
        sub.getStyleClass().add("section-description");

        HBox stats = new HBox(12);
        String[] names = {"TIME", "ON CPU", "FINISHED", "WAITING", "CONTEXT SWITCHES"};
        for (int i = 0; i < names.length; i++) {
            Label n = new Label(names[i]);
            n.getStyleClass().add("field-label");
            statValues[i] = new Label("0");
            statValues[i].getStyleClass().add("stat-chip-value");
            VBox chip = new VBox(2, n, statValues[i]);
            chip.getStyleClass().add("stat-chip");
            stats.getChildren().add(chip);
        }

        board.setPrefHeight(BOARD_H);
        board.setMinHeight(BOARD_H);
        board.setMaxHeight(BOARD_H);
        HBox.setHgrow(board, Priority.ALWAYS);
        board.widthProperty().addListener((o, a, b) -> relayout(time.get(), false));

        logScroll.setFitToWidth(true);
        logScroll.setPrefWidth(270);
        logScroll.setMinWidth(260);
        logScroll.setPrefHeight(BOARD_H);
        logScroll.setMinHeight(BOARD_H);
        logScroll.setMaxHeight(BOARD_H);
        logScroll.getStyleClass().add("log-scroll");
        logBox.setPadding(new Insets(10));
        logBox.getStyleClass().add("log-box");
        Label logTitle = new Label("EVENT LOG");
        logTitle.getStyleClass().add("field-label");
        VBox logPane = new VBox(8, logTitle, logScroll);

        HBox body = new HBox(16, board, logPane);

        buildEvents();
        buildTokens();

        getChildren().addAll(new VBox(4, title, sub), stats, body);

        time.addListener((o, a, b) -> refresh(b.doubleValue()));
        Platform.runLater(() -> refresh(time.get()));
    }

    // -------------------------------------------------------------- setup

    private Engine.Row row(int pid) {
        for (Engine.Row r : run.rows) if (r.pid == pid) return r;
        return null;
    }

    private void buildTokens() {
        for (Engine.Row r : run.rows) {
            Color c = Theme.forPid(r.pid);
            Label id = new Label("P" + r.pid);
            id.setTextFill(Theme.textOn(c));
            id.setStyle("-fx-font-weight: bold; -fx-font-size: 15px;");
            Label rem = new Label();
            rem.setTextFill(Theme.textOn(c));
            rem.setStyle("-fx-font-size: 10px;");
            Label det = new Label();
            det.setTextFill(Theme.textOn(c));
            det.setStyle("-fx-font-size: 10px;");
            HBox line = new HBox(6, rem);
            line.setAlignment(Pos.CENTER);
            Rectangle track = new Rectangle(TOKEN_W - 16, 4, Color.web("#00000040"));
            track.setArcWidth(4);
            track.setArcHeight(4);
            Rectangle fill = new Rectangle(TOKEN_W - 16, 4, Theme.textOn(c));
            fill.setArcWidth(4);
            fill.setArcHeight(4);
            StackPane bar = new StackPane(track, fill);
            StackPane.setAlignment(fill, Pos.CENTER_LEFT);
            bar.setMaxSize(TOKEN_W - 16, 4);
            VBox inner = new VBox(1, id, line, bar);
            inner.setAlignment(Pos.CENTER);
            StackPane node = new StackPane(inner);
            node.setPrefSize(TOKEN_W, TOKEN_H);
            node.setMinSize(TOKEN_W, TOKEN_H);
            node.setMaxSize(TOKEN_W, TOKEN_H);
            node.setStyle("-fx-background-color: " + Theme.hex(c)
                    + "; -fx-background-radius: 12; -fx-effect: dropshadow(gaussian, "
                    + "rgba(0,0,0,0.45), 8, 0.1, 0, 3);");
            node.setOpacity(0);
            tokens.put(r.pid, new Token(node, fill, rem, det));
        }
    }

    private void buildEvents() {
        boolean[] started = new boolean[run.rows.size() + 2];
        for (Engine.Row r : run.rows) {
            events.add(new Event(r.arrival, "P" + r.pid + " arrives (burst " + r.burst
                    + ", priority " + r.priority + ")", Theme.MUTED));
        }
        for (Result.GanttSegment s : run.gantt) {
            String label = s.getLabel();
            if (label.equals("CS")) {
                events.add(new Event(s.getStartTime(), "Context switch for "
                        + (s.getEndTime() - s.getStartTime()) + " unit(s)", Theme.MUTED));
            } else if (label.equals("IDLE")) {
                events.add(new Event(s.getStartTime(), "CPU idle until t = " + s.getEndTime(), Theme.MUTED));
            } else {
                int pid = Integer.parseInt(label.substring(1));
                Engine.Row r = row(pid);
                Color c = Theme.forPid(pid);
                if (!started[pid]) {
                    started[pid] = true;
                    events.add(new Event(s.getStartTime(), label + " gets the CPU for the first time"
                            + " (response " + r.rt + ")", c));
                } else {
                    events.add(new Event(s.getStartTime(), label + " resumes on the CPU", c));
                }
                if (r.completion == s.getEndTime()) {
                    events.add(new Event(s.getEndTime(), label + " finishes (turnaround " + r.tat
                            + ", waiting " + r.wt + ")", Theme.MINT));
                } else {
                    events.add(new Event(s.getEndTime(), label + " leaves the CPU, "
                            + remainingAt(pid, s.getEndTime()) + " left", c));
                }
            }
        }
        events.sort((a, b) -> Integer.compare(a.time, b.time));
    }

    // -------------------------------------------------------------- state

    private int executedBefore(int pid, int u) {
        int sum = 0;
        for (Result.GanttSegment s : run.gantt) {
            if (s.getLabel().equals("P" + pid)) {
                sum += Math.max(0, Math.min(u, s.getEndTime()) - s.getStartTime());
            }
        }
        return sum;
    }

    private int remainingAt(int pid, int u) {
        return row(pid).burst - executedBefore(pid, u);
    }

    private String runningLabel(int u) {
        for (Result.GanttSegment s : run.gantt) {
            if (s.getStartTime() <= u && u < s.getEndTime()) return s.getLabel();
        }
        return "";
    }

    private Engine.Chip chip(List<Engine.Chip> list, int pid) {
        for (Engine.Chip c : list) if (c.pid == pid) return c;
        return null;
    }

    private void refresh(double t) {
        int u = t >= run.endTime ? run.endTime : (int) Math.floor(t + 1e-9);
        if (u == lastUnit) return;
        boolean forward = lastUnit != Integer.MIN_VALUE && u > lastUnit;
        lastUnit = u;
        relayout(t, forward);
        updateLog(u);
    }

    /** Works out the lane and slot of every token for unit u and moves them there. */
    private void relayout(double t, boolean animate) {
        if (board.getWidth() <= 0) return;
        int u = t >= run.endTime ? run.endTime : (int) Math.floor(t + 1e-9);
        String running = runningLabel(u);
        int runningPid = running.startsWith("P") ? Integer.parseInt(running.substring(1)) : -1;

        Engine.QueueState snap = null;
        if (acs && !run.states.isEmpty()) {
            snap = run.states.get(Math.min(u + 1, run.states.size() - 1));
        }

        List<List<Integer>> laneList = new ArrayList<>();
        for (int i = 0; i < lanes.length; i++) laneList.add(new ArrayList<>());
        Map<Integer, Integer> priorityShown = new HashMap<>();

        List<Engine.Row> rows = new ArrayList<>(run.rows);
        rows.sort((a, b) -> a.arrival != b.arrival ? Integer.compare(a.arrival, b.arrival)
                : Integer.compare(a.pid, b.pid));
        List<Integer> doneOrder = new ArrayList<>();
        List<Engine.Row> byDone = new ArrayList<>(run.rows);
        byDone.sort((a, b) -> Integer.compare(a.completion, b.completion));

        for (Engine.Row r : rows) {
            priorityShown.put(r.pid, r.priority);
            if (r.completion <= u) continue;
            if (r.arrival > u) {
                laneList.get(0).add(r.pid);
            } else if (r.pid == runningPid) {
                laneList.get(cpuLane).add(r.pid);
            } else if (acs) {
                Engine.Chip c2 = snap == null ? null : chip(snap.tier2, r.pid);
                Engine.Chip c1 = snap == null ? null : chip(snap.tier1, r.pid);
                if (c2 != null) {
                    laneList.get(2).add(r.pid);
                    priorityShown.put(r.pid, c2.priority);
                } else {
                    laneList.get(1).add(r.pid);
                    if (c1 != null) priorityShown.put(r.pid, c1.priority);
                }
            } else {
                laneList.get(1).add(r.pid);
            }
        }
        for (Engine.Row r : byDone) {
            if (r.completion <= u) laneList.get(doneLane).add(r.pid);
        }
        if (acs && snap != null) {
            orderLike(laneList.get(1), snap.tier1);
            orderLike(laneList.get(2), snap.tier2);
        } else if (!acs) {
            laneList.get(1).sort((a, b) -> Integer.compare(remainingAt(a, u), remainingAt(b, u)));
        }

        // board background
        double w = board.getWidth();
        int n = lanes.length;
        double gap = 12;
        double colW = (w - gap * (n - 1)) / n;
        boolean sizeChanged = Math.abs(w - lastWidth) > 0.5;
        lastWidth = w;
        if (board.getChildren().size() < n || sizeChanged) drawColumns(colW, gap);

        int perRow = Math.max(1, (int) Math.floor((colW - 16 + 8) / (TOKEN_W + 8)));
        for (int lane = 0; lane < n; lane++) {
            List<Integer> list = laneList.get(lane);
            for (int slot = 0; slot < list.size(); slot++) {
                int pid = list.get(slot);
                Token tk = tokens.get(pid);
                if (!board.getChildren().contains(tk.node)) board.getChildren().add(tk.node);
                double x = lane * (colW + gap) + 8 + (slot % perRow) * (TOKEN_W + 8);
                double y = HEAD_H + 14 + (slot / perRow) * (TOKEN_H + 10);
                if (lane == cpuLane) {
                    x = lane * (colW + gap) + (colW - TOKEN_W) / 2;
                    y = HEAD_H + 46;
                }
                int rem = remainingAt(pid, u);
                Engine.Row r = row(pid);
                tk.remaining.setText(lane == doneLane ? "done" : rem + " left"
                        + (lane == 2 && acs ? "  pri " + priorityShown.get(pid) : ""));
                tk.fill.setWidth(Math.max(0, tk.fullBar * (lane == doneLane ? 1.0 : (double) (r.burst - rem) / r.burst)));
                moveTo(tk, x, y, animate && tk.lane != -2, tk.lane != lane);
                tk.lane = lane;
                tk.slot = slot;
            }
        }

        // note under the CPU token
        if (running.equals("CS")) cpuNote.setText("context switch");
        else if (running.equals("IDLE")) cpuNote.setText("idle, nothing ready");
        else if (running.isEmpty() && u >= run.endTime) cpuNote.setText("all done");
        else if (running.startsWith("P")) cpuNote.setText("running");
        else cpuNote.setText("");
        cpuNote.setLayoutX(cpuLane * (colW + gap) + (colW - 130) / 2);
        cpuNote.setLayoutY(HEAD_H + 110);

        int finished = laneList.get(doneLane).size();
        int waiting = 0;
        for (int i = 1; i < cpuLane; i++) waiting += laneList.get(i).size();
        int cs = 0;
        for (Result.GanttSegment sg : run.gantt) {
            if (sg.getLabel().equals("CS") && sg.getStartTime() <= u && u < run.endTime) cs++;
        }
        statValues[0].setText("t = " + u);
        statValues[1].setText(running.isEmpty() ? "-" : running);
        statValues[2].setText(finished + " / " + run.rows.size());
        statValues[3].setText(String.valueOf(waiting));
        statValues[4].setText(String.valueOf(cs));
    }

    private void orderLike(List<Integer> lane, List<Engine.Chip> order) {
        List<Integer> sorted = new ArrayList<>();
        for (Engine.Chip c : order) if (lane.contains(c.pid)) sorted.add(c.pid);
        for (Integer p : lane) if (!sorted.contains(p)) sorted.add(p);
        lane.clear();
        lane.addAll(sorted);
    }

    private void drawColumns(double colW, double gap) {
        // keep tokens, rebuild backgrounds under them
        List<javafx.scene.Node> keep = new ArrayList<>();
        for (Token t : tokens.values()) keep.add(t.node);
        board.getChildren().clear();
        for (int i = 0; i < lanes.length; i++) {
            Rectangle bg = new Rectangle(i * (colW + gap), 0, colW, BOARD_H);
            bg.setArcWidth(14);
            bg.setArcHeight(14);
            boolean cpu = i == cpuLane;
            bg.setFill(cpu ? Color.web("#1F1A10") : Color.web("#101613"));
            bg.setStroke(cpu ? Theme.AMBER : Theme.LINE);
            if (!cpu) bg.getStrokeDashArray().addAll(6.0, 5.0);
            Label head = new Label(lanes[i]);
            head.getStyleClass().add("lane-title");
            head.setLayoutX(i * (colW + gap) + 12);
            head.setLayoutY(10);
            board.getChildren().addAll(bg, head);
        }
        board.getChildren().add(cpuNote);
        cpuNote.getStyleClass().add("lane-empty");
        cpuNote.setPrefWidth(130);
        cpuNote.setAlignment(Pos.CENTER);
        for (javafx.scene.Node n : keep) board.getChildren().add(n);
    }

    private void moveTo(Token tk, double x, double y, boolean animate, boolean laneChanged) {
        if (!animate) {
            tk.node.setLayoutX(x);
            tk.node.setLayoutY(y);
            tk.node.setOpacity(1);
            return;
        }
        Timeline tl = new Timeline(new KeyFrame(Duration.millis(laneChanged ? 420 : 260),
                new KeyValue(tk.node.layoutXProperty(), x, Interpolator.EASE_BOTH),
                new KeyValue(tk.node.layoutYProperty(), y, Interpolator.EASE_BOTH),
                new KeyValue(tk.node.opacityProperty(), 1.0)));
        tl.play();
    }

    // -------------------------------------------------------------- log

    private void updateLog(int u) {
        int count = 0;
        while (count < events.size() && events.get(count).time <= u) count++;
        if (count < logShown) {
            logBox.getChildren().clear();
            logShown = 0;
        }
        for (int i = logShown; i < count; i++) {
            Event e = events.get(i);
            Label time = new Label("[t=" + e.time + "]");
            time.setStyle("-fx-text-fill: #F5A524; -fx-font-size: 11px; -fx-font-weight: bold;");
            time.setMinWidth(46);
            Label text = new Label(e.text);
            text.setWrapText(true);
            text.setStyle("-fx-text-fill: " + Theme.hex(e.color) + "; -fx-font-size: 11px;");
            HBox line = new HBox(6, time, text);
            HBox.setHgrow(text, Priority.ALWAYS);
            logBox.getChildren().add(line);
            FadeTransition f = new FadeTransition(Duration.millis(260), line);
            f.setFromValue(0);
            f.setToValue(1);
            f.play();
        }
        logShown = count;
        Platform.runLater(() -> logScroll.setVvalue(1.0));
    }
}
