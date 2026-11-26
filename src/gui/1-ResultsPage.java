package gui;

import scheduler.ACS;
import scheduler.SJF;

import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.collections.FXCollections;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.control.Label;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.paint.Color;
import javafx.scene.shape.Rectangle;
import javafx.util.Duration;

import java.util.List;
import java.util.function.DoubleConsumer;

/** Averages, comparison bars and per-process tables, all animated on entry. */
public class ResultsPage extends VBox {

    private static final Color SJF_COLOR = Theme.MINT;
    private static final Color ACS_COLOR = Theme.AMBER;

    public ResultsPage(List<Engine.Run> runs) {
        setSpacing(22);
        int step = 0;

        HBox cards = new HBox(18);
        for (Engine.Run r : runs) {
            VBox card = summaryCard(r);
            HBox.setHgrow(card, Priority.ALWAYS);
            cards.getChildren().add(card);
            Theme.appear(card, 80 * step++);
        }
        getChildren().add(cards);

        if (runs.size() == 2) {
            VBox cmp = comparison(runs.get(0), runs.get(1));
            getChildren().add(cmp);
            Theme.appear(cmp, 80 * step++);
        }

        for (Engine.Run r : runs) {
            VBox t = table(r);
            getChildren().add(t);
            Theme.appear(t, 80 * step++);
        }
    }

    private Color colorOf(Engine.Run r) {
        return r.name.startsWith("ACS") ? ACS_COLOR : SJF_COLOR;
    }

    private VBox summaryCard(Engine.Run r) {
        Color c = colorOf(r);
        Label dot = new Label("\u25CF");
        dot.setTextFill(c);
        Label name = new Label(r.name.toUpperCase());
        name.getStyleClass().add("card-title");
        HBox head = new HBox(8, dot, name);
        head.setAlignment(Pos.CENTER_LEFT);

        FlowPane stats = new FlowPane(26, 14);
        stats.getChildren().addAll(
                stat("AVG WAITING", r.avgWT, "%.2f", c),
                stat("AVG TURNAROUND", r.avgTAT, "%.2f", c),
                stat("AVG RESPONSE", r.avgRT, "%.2f", c),
                stat("CPU USED", r.utilization, "%.1f%%", c),
                stat("CONTEXT SWITCHES", r.csCount, "%.0f", c),
                stat("FINISHES AT", r.endTime, "%.0f", c));

        VBox card = new VBox(14, head, stats);
        card.getStyleClass().add("info-card");
        card.setPadding(new Insets(20));
        return card;
    }

    private VBox stat(String label, double value, String fmt, Color c) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        Label v = new Label(String.format(fmt, 0.0));
        v.getStyleClass().add("big-number");
        v.setTextFill(Color.web("#ECE6D8"));
        countUp(value, 900, x -> v.setText(String.format(fmt, x)));
        VBox box = new VBox(4, l, v);
        box.setMinWidth(120);
        return box;
    }

    private void countUp(double to, double ms, DoubleConsumer sink) {
        SimpleDoubleProperty p = new SimpleDoubleProperty(0);
        p.addListener((o, a, b) -> sink.accept(b.doubleValue()));
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(p, 0.0)),
                new KeyFrame(Duration.millis(ms), new KeyValue(p, to, Interpolator.EASE_OUT)));
        t.play();
    }

    private VBox comparison(Engine.Run sjf, Engine.Run acs) {
        Label title = new Label("SJF vs ACS");
        title.getStyleClass().add("section-title");
        Label sub = new Label("Lower is better. Bars grow from zero when this page opens.");
        sub.getStyleClass().add("section-description");

        VBox bars = new VBox(16);
        bars.getChildren().addAll(
                barGroup("Average waiting time", sjf.avgWT, acs.avgWT),
                barGroup("Average turnaround time", sjf.avgTAT, acs.avgTAT),
                barGroup("Average response time", sjf.avgRT, acs.avgRT));

        HBox legend = new HBox(18, legendItem("Preemptive SJF", SJF_COLOR), legendItem("ACS", ACS_COLOR));
        VBox panel = new VBox(14, title, sub, legend, bars);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(22));
        return panel;
    }

    private HBox legendItem(String text, Color c) {
        Rectangle r = new Rectangle(12, 12, c);
        r.setArcWidth(4);
        r.setArcHeight(4);
        Label l = new Label(text);
        l.getStyleClass().add("section-description");
        HBox h = new HBox(8, r, l);
        h.setAlignment(Pos.CENTER_LEFT);
        return h;
    }

    private VBox barGroup(String name, double a, double b) {
        Label l = new Label(name);
        l.getStyleClass().add("field-label");
        double max = Math.max(0.0001, Math.max(a, b));
        VBox box = new VBox(7, l, bar(a, max, SJF_COLOR), bar(b, max, ACS_COLOR));
        return box;
    }

    private HBox bar(double value, double max, Color c) {
        double full = 560;
        StackPane track = new StackPane();
        track.setMinSize(full, 22);
        track.setPrefSize(full, 22);
        track.setMaxSize(full, 22);
        track.setStyle("-fx-background-color: #161D1A; -fx-background-radius: 11;");
        Rectangle fill = new Rectangle(0, 22, c);
        fill.setArcWidth(22);
        fill.setArcHeight(22);
        StackPane.setAlignment(fill, Pos.CENTER_LEFT);
        track.getChildren().add(fill);

        double target = Math.max(value == 0 ? 0 : 8, full * value / max);
        Timeline t = new Timeline(
                new KeyFrame(Duration.ZERO, new KeyValue(fill.widthProperty(), 0)),
                new KeyFrame(Duration.millis(950), new KeyValue(fill.widthProperty(), target, Interpolator.EASE_BOTH)));
        t.setDelay(Duration.millis(250));
        t.play();

        Label num = new Label(String.format("%.2f", 0.0));
        num.getStyleClass().add("bar-value");
        countUp(value, 1100, x -> num.setText(String.format("%.2f", x)));
        HBox row = new HBox(12, track, num);
        row.setAlignment(Pos.CENTER_LEFT);
        return row;
    }

    private VBox table(Engine.Run r) {
        Label title = new Label(r.name + " per process");
        title.getStyleClass().add("section-title");

        TableView<Engine.Row> tv = new TableView<>(FXCollections.observableArrayList(r.rows));
        tv.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        tv.setFixedCellSize(38);
        tv.setPrefHeight(r.rows.size() * 38 + 42);
        tv.setMinHeight(r.rows.size() * 38 + 42);
        tv.getStyleClass().add("process-table");
        tv.setSelectionModel(null);

        TableColumn<Engine.Row, String> p = new TableColumn<>("PROCESS");
        p.setCellValueFactory(d -> new ReadOnlyStringWrapper("P" + d.getValue().pid));
        tv.getColumns().add(p);
        addCol(tv, "ARRIVAL", x -> x.arrival);
        addCol(tv, "BURST", x -> x.burst);
        addCol(tv, "PRIORITY", x -> x.priority);
        addCol(tv, "COMPLETION", x -> x.completion);
        addCol(tv, "TURNAROUND", x -> x.tat);
        addCol(tv, "WAITING", x -> x.wt);
        addCol(tv, "RESPONSE", x -> x.rt);

        VBox panel = new VBox(12, title, tv);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(22));
        return panel;
    }

    private void addCol(TableView<Engine.Row> tv, String name, java.util.function.ToIntFunction<Engine.Row> f) {
        TableColumn<Engine.Row, Number> c = new TableColumn<>(name);
        c.setCellValueFactory(d -> new ReadOnlyIntegerWrapper(f.applyAsInt(d.getValue())));
        tv.getColumns().add(c);
    }
}
