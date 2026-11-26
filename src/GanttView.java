import javafx.animation.FadeTransition;
import javafx.beans.property.DoubleProperty;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.effect.DropShadow;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Pane;
import javafx.scene.layout.Region;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Line;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;
import javafx.util.Duration;

import java.util.ArrayList;
import java.util.List;

/**
 * Gantt chart whose blocks grow as the shared playback time moves.
 * Every block, label and the playhead are bound to the time property.
 */
public class GanttView extends VBox {

    private static final double HEIGHT = 58;
    private static final double TOP = 8;

    private final double pxPerUnit;
    private final Pane canvas = new Pane();
    private final Line playhead = new Line();
    private final List<Rectangle> fills = new ArrayList<>();
    private final List<Text> labels = new ArrayList<>();
    private final Engine.Run run;
    private final List<Result.GanttSegment> segments;

    public GanttView(Engine.Run run, DoubleProperty time, double availableWidth) {
        this.run = run;
        this.segments = run.gantt;
        setSpacing(10);
        getStyleClass().add("gantt-box");

        Label title = new Label(run.name.toUpperCase());
        title.getStyleClass().add("gantt-title");
        Label meta = new Label("Finishes at t = " + run.endTime
                + "   |   " + run.csCount + " context switch" + (run.csCount == 1 ? "" : "es")
                + "   |   CPU " + String.format("%.1f%%", run.utilization));
        meta.getStyleClass().add("gantt-meta");
        Region grow = new Region();
        HBox.setHgrow(grow, javafx.scene.layout.Priority.ALWAYS);
        HBox head = new HBox(12, title, grow, meta);
        head.setAlignment(Pos.CENTER_LEFT);

        double end = Math.max(1, run.endTime);
        pxPerUnit = Math.max(22, Math.min(64, (availableWidth - 40) / end));
        double width = end * pxPerUnit;

        canvas.setPrefSize(width + 24, HEIGHT + 46);
        canvas.setMinSize(width + 24, HEIGHT + 46);

        // dim track so the full length is visible before playback reaches it
        for (Result.GanttSegment s : segments) {
            Rectangle track = new Rectangle(x(s.getStartTime()), TOP, w(s), HEIGHT);
            track.setArcWidth(12);
            track.setArcHeight(12);
            track.setFill(Color.web("#161D1A"));
            track.setStroke(Theme.LINE);
            canvas.getChildren().add(track);
        }

        for (Result.GanttSegment s : segments) {
            Color base = Theme.forLabel(s.getLabel());
            Rectangle fill = new Rectangle(x(s.getStartTime()), TOP, 0, HEIGHT);
            fill.setArcWidth(12);
            fill.setArcHeight(12);
            fill.setFill(base);
            if (s.getLabel().equals("IDLE")) {
                fill.setStroke(Theme.MUTED);
                fill.getStrokeDashArray().addAll(5.0, 4.0);
            } else {
                fill.setStroke(base.brighter());
            }
            canvas.getChildren().add(fill);
            fills.add(fill);

            String name = s.getLabel().equals("CS") ? "CS" : s.getLabel();
            Text t = new Text(name);
            t.setFont(Font.font("System", FontWeight.BOLD, 14));
            t.setFill(Theme.textOn(base));
            t.setOpacity(0);
            canvas.getChildren().add(t);
            labels.add(t);
        }

        // time axis
        List<Integer> marks = new ArrayList<>();
        marks.add(0);
        for (Result.GanttSegment s : segments) {
            if (!marks.contains(s.getEndTime())) marks.add(s.getEndTime());
        }
        double lastX = -100;
        for (int mark : marks) {
            double mx = x(mark);
            Text tx = new Text(String.valueOf(mark));
            tx.setFont(Font.font("System", FontWeight.NORMAL, 12));
            tx.setFill(Theme.MUTED);
            double tw = tx.getLayoutBounds().getWidth();
            if (mx - tw / 2 - lastX < tw + 6 && mark != marks.get(marks.size() - 1)) continue;
            tx.setX(mx - tw / 2);
            tx.setY(TOP + HEIGHT + 22);
            Line tick = new Line(mx, TOP + HEIGHT, mx, TOP + HEIGHT + 6);
            tick.setStroke(Theme.MUTED);
            canvas.getChildren().addAll(tick, tx);
            lastX = mx;
        }

        playhead.setStartY(TOP - 6);
        playhead.setEndY(TOP + HEIGHT + 6);
        playhead.setStroke(Theme.AMBER);
        playhead.setStrokeWidth(2.5);
        playhead.setEffect(new DropShadow(10, Theme.AMBER));
        canvas.getChildren().add(playhead);

        ScrollPane scroll = new ScrollPane(canvas);
        scroll.setFitToHeight(true);
        scroll.setVbarPolicy(ScrollPane.ScrollBarPolicy.NEVER);
        scroll.setHbarPolicy(ScrollPane.ScrollBarPolicy.AS_NEEDED);
        scroll.getStyleClass().add("gantt-scroll");
        scroll.setPrefHeight(HEIGHT + 70);
        scroll.setPadding(new Insets(0));

        getChildren().addAll(head, scroll);

        time.addListener((o, a, b) -> update(b.doubleValue()));
        update(time.get());
    }

    private double x(double t) {
        return 12 + t * pxPerUnit;
    }

    private double w(Result.GanttSegment s) {
        return (s.getEndTime() - s.getStartTime()) * pxPerUnit;
    }

    private void update(double t) {
        for (int i = 0; i < segments.size(); i++) {
            Result.GanttSegment s = segments.get(i);
            double done = Math.max(0, Math.min(t - s.getStartTime(), s.getEndTime() - s.getStartTime()));
            Rectangle r = fills.get(i);
            r.setWidth(done * pxPerUnit);
            Text label = labels.get(i);
            double tw = label.getLayoutBounds().getWidth();
            boolean fits = r.getWidth() > tw + 10;
            label.setOpacity(fits ? 1 : 0);
            label.setX(r.getX() + (r.getWidth() - tw) / 2);
            label.setY(TOP + HEIGHT / 2 + 5);
        }
        double px = x(Math.min(t, run.endTime));
        playhead.setStartX(px);
        playhead.setEndX(px);
    }

    public void flash() {
        FadeTransition f = new FadeTransition(Duration.millis(300), this);
        f.setFromValue(0.4);
        f.setToValue(1);
        f.play();
    }
}
