import javafx.animation.AnimationTimer;
import javafx.animation.FadeTransition;
import javafx.animation.Interpolator;
import javafx.animation.KeyFrame;
import javafx.animation.KeyValue;
import javafx.animation.Timeline;
import javafx.application.Application;
import javafx.beans.property.DoubleProperty;
import javafx.beans.property.IntegerProperty;
import javafx.beans.property.SimpleDoubleProperty;
import javafx.beans.property.SimpleIntegerProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ScrollPane;
import javafx.scene.control.Slider;
import javafx.scene.control.TableColumn;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.cell.TextFieldTableCell;
import javafx.scene.input.KeyCode;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.FlowPane;
import javafx.scene.layout.HBox;
import javafx.scene.layout.Priority;
import javafx.scene.layout.Region;
import javafx.scene.layout.StackPane;
import javafx.scene.layout.VBox;
import javafx.scene.shape.Circle;
import javafx.stage.Stage;
import javafx.util.Duration;
import javafx.util.StringConverter;

import java.util.ArrayList;
import java.util.List;

/**
 * CPU Scheduling Simulator GUI.
 * Pages: Setup, Simulation (animated Gantt + ACS queues), Results.
 * The scheduling logic stays in SJF and ACS; Engine only reads their Result.
 */
public class MainApp extends Application {

    /** Editable input row for the process table. */
    public static class InputRow {
        final IntegerProperty arrival = new SimpleIntegerProperty();
        final IntegerProperty burst = new SimpleIntegerProperty();
        final IntegerProperty priority = new SimpleIntegerProperty();

        InputRow(int a, int b, int p) {
            arrival.set(a);
            burst.set(b);
            priority.set(p);
        }
    }

    private final ObservableList<InputRow> rows = FXCollections.observableArrayList();
    private final ComboBox<String> sourceBox = new ComboBox<>();
    private final ComboBox<String> algorithmBox = new ComboBox<>();
    private final TextField quantumField = new TextField("3");
    private final TextField csField = new TextField("0");
    private final TextField addArrival = new TextField();
    private final TextField addBurst = new TextField();
    private final TextField addPriority = new TextField();
    private final Label message = new Label();
    private final Label statusText = new Label("READY");
    private final Circle statusDot = new Circle(5);
    private final StackPane stage = new StackPane();
    private final List<Button> navButtons = new ArrayList<>();
    private final Node[] pages = new Node[3];
    private int currentPage = -1;
    private boolean loading;

    private final DoubleProperty time = new SimpleDoubleProperty(0);
    private final Slider scrubber = new Slider(0, 1, 0);
    private final Label clock = new Label("t = 0");
    private final Button playButton = new Button();
    private final Slider speedSlider = new Slider(0.5, 4, 1);
    private final Label speedLabel = new Label("1.0x");
    private AnimationTimer timer;
    private boolean playing;
    private boolean syncing;
    private double endTime;
    private long lastNanos;
    private boolean hasRun;

    @Override
    public void start(Stage primary) {
        BorderPane root = new BorderPane();
        root.getStyleClass().add("root-pane");
        root.setLeft(buildSidebar());
        root.setTop(buildHeader());
        root.setCenter(stage);

        pages[0] = wrap(buildSetupPage());
        pages[1] = wrap(placeholder("Run a simulation to see the animated Gantt chart."));
        pages[2] = wrap(placeholder("Results appear here after a run."));
        stage.getChildren().addAll(pages);

        Scene scene = new Scene(root, 1280, 820);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());
        scene.setOnKeyPressed(e -> {
            if (e.getCode() == KeyCode.SPACE && currentPage == 1 && hasRun
                    && !(scene.getFocusOwner() instanceof TextField)
                    && !(scene.getFocusOwner() instanceof ComboBox)) {
                togglePlay();
                e.consume();
            }
        });

        primary.setTitle("CPU Scheduling Simulator");
        primary.setMinWidth(1100);
        primary.setMinHeight(700);
        primary.setScene(scene);
        primary.show();

        loadTestCase(1);
        show(0);
        pulseDot();
    }

    // ------------------------------------------------------------ shell

    private VBox buildSidebar() {
        Label mark = new Label("CS");
        mark.getStyleClass().add("logo-mark");
        Label name = new Label("SCHEDULER");
        name.getStyleClass().add("brand-name");
        Label sub = new Label("SJF  \u00B7  ACS");
        sub.getStyleClass().add("brand-subtitle");
        HBox brand = new HBox(12, mark, new VBox(3, name, sub));
        brand.setAlignment(Pos.CENTER_LEFT);

        Label menu = new Label("WORKSPACE");
        menu.getStyleClass().add("menu-title");

        VBox nav = new VBox(8,
                navButton("1", "Setup", 0),
                navButton("2", "Simulation", 1),
                navButton("3", "Results", 2));

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);
        Label foot = new Label("CS241  \u00B7  Assignment 2");
        foot.getStyleClass().add("sidebar-footer");

        VBox side = new VBox(26, brand, menu, nav, spacer, foot);
        side.setPadding(new Insets(28, 18, 24, 18));
        side.setPrefWidth(225);
        side.getStyleClass().add("sidebar");
        return side;
    }

    private Button navButton(String number, String text, int page) {
        Button b = new Button(number + "      " + text);
        b.setMaxWidth(Double.MAX_VALUE);
        b.setAlignment(Pos.CENTER_LEFT);
        b.getStyleClass().add("nav-button");
        b.setOnAction(e -> show(page));
        navButtons.add(b);
        if (page > 0) b.setDisable(true);
        return b;
    }

    private HBox buildHeader() {
        Label title = new Label("CPU SCHEDULING SIMULATOR");
        title.getStyleClass().add("header-title");
        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);
        statusDot.setFill(Theme.MINT);
        statusText.getStyleClass().add("status-text");
        HBox pill = new HBox(8, statusDot, statusText);
        pill.setAlignment(Pos.CENTER);
        pill.getStyleClass().add("status-pill");
        HBox h = new HBox(15, title, spacer, pill);
        h.setAlignment(Pos.CENTER_LEFT);
        h.setPadding(new Insets(18, 30, 18, 30));
        h.getStyleClass().add("top-header");
        return h;
    }

    private ScrollPane wrap(Node content) {
        ScrollPane sp = new ScrollPane(content);
        sp.setFitToWidth(true);
        sp.getStyleClass().add("page-scroll");
        return sp;
    }

    private VBox placeholder(String text) {
        Label l = new Label(text);
        l.getStyleClass().add("section-description");
        VBox v = new VBox(l);
        v.setPadding(new Insets(40));
        return v;
    }

    private void pulseDot() {
        FadeTransition f = new FadeTransition(Duration.millis(900), statusDot);
        f.setFromValue(1);
        f.setToValue(0.25);
        f.setAutoReverse(true);
        f.setCycleCount(FadeTransition.INDEFINITE);
        f.play();
    }

    private void show(int index) {
        if (index == currentPage) return;
        for (int i = 0; i < pages.length; i++) {
            pages[i].setVisible(i == index);
            pages[i].setManaged(i == index);
        }
        navButtons.forEach(b -> b.getStyleClass().remove("nav-button-active"));
        navButtons.get(index).getStyleClass().add("nav-button-active");
        currentPage = index;
        Node n = pages[index];
        n.setOpacity(0);
        n.setTranslateX(26);
        FadeTransition f = new FadeTransition(Duration.millis(300), n);
        f.setToValue(1);
        Timeline t = new Timeline(new KeyFrame(Duration.millis(300),
                new KeyValue(n.translateXProperty(), 0, Interpolator.EASE_OUT)));
        f.play();
        t.play();
    }

    // ------------------------------------------------------------ setup page

    private VBox buildSetupPage() {
        VBox page = new VBox(22);
        page.setPadding(new Insets(28, 32, 32, 32));

        Label title = new Label("Set up a simulation");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Pick a test case or enter your own processes, choose the algorithm, then run.");
        sub.getStyleClass().add("page-subtitle");
        VBox titles = new VBox(6, title, sub);

        HBox cards = new HBox(16,
                infoCard("ALGORITHMS", "SJF and ACS", Theme.AMBER),
                infoCard("ACS TIERS", "RR, Priority, Aging", Theme.MINT),
                infoCard("INPUT", "2 test cases or custom", Theme.CORAL));

        VBox config = configPanel();
        config.setPrefWidth(360);
        config.setMinWidth(340);
        VBox processes = processPanel();
        HBox.setHgrow(processes, Priority.ALWAYS);
        HBox main = new HBox(18, config, processes);

        page.getChildren().addAll(titles, cards, main);
        int i = 0;
        for (Node n : page.getChildren()) Theme.appear(n, 70 * i++);
        return page;
    }

    private VBox infoCard(String title, String value, javafx.scene.paint.Color c) {
        Label bar = new Label();
        bar.setMinSize(34, 4);
        bar.setMaxSize(34, 4);
        bar.setStyle("-fx-background-color: " + Theme.hex(c) + "; -fx-background-radius: 2;");
        Label t = new Label(title);
        t.getStyleClass().add("card-title");
        Label v = new Label(value);
        v.getStyleClass().add("card-value");
        VBox card = new VBox(10, bar, t, v);
        card.getStyleClass().add("info-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        Theme.hoverLift(card);
        return card;
    }

    private VBox configPanel() {
        Label title = new Label("Simulation setup");
        title.getStyleClass().add("section-title");

        sourceBox.getItems().addAll("Test Case 1", "Test Case 2", "Custom Input");
        sourceBox.setValue("Test Case 1");
        sourceBox.setMaxWidth(Double.MAX_VALUE);
        sourceBox.setOnAction(e -> {
            if (loading) return;
            String v = sourceBox.getValue();
            if ("Test Case 1".equals(v)) loadTestCase(1);
            else if ("Test Case 2".equals(v)) loadTestCase(2);
            else {
                rows.clear();
                say("Custom input: add your processes on the right.");
            }
        });

        algorithmBox.getItems().addAll("Preemptive SJF", "ACS", "Both algorithms");
        algorithmBox.setValue("Both algorithms");
        algorithmBox.setMaxWidth(Double.MAX_VALUE);

        VBox q = field("TIME QUANTUM (Q)", quantumField);
        VBox c = field("CONTEXT SWITCH (CS)", csField);
        HBox params = new HBox(12, q, c);
        HBox.setHgrow(q, Priority.ALWAYS);
        HBox.setHgrow(c, Priority.ALWAYS);

        Button run = new Button("RUN SIMULATION");
        run.getStyleClass().add("primary-button");
        run.setMaxWidth(Double.MAX_VALUE);
        run.setOnAction(e -> runSimulation());
        Theme.hoverLift(run);

        message.setWrapText(true);
        message.getStyleClass().add("status-message");

        VBox panel = new VBox(14, title,
                labelled("INPUT SOURCE", sourceBox),
                labelled("ALGORITHM", algorithmBox),
                params, run, message);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(22));
        return panel;
    }

    private VBox field(String label, TextField f) {
        return labelled(label, f);
    }

    private VBox labelled(String label, Node n) {
        Label l = new Label(label);
        l.getStyleClass().add("field-label");
        return new VBox(7, l, n);
    }

    private VBox processPanel() {
        Label title = new Label("Processes");
        title.getStyleClass().add("section-title");
        Label hint = new Label("Double-click Arrival, Burst or Priority to edit.");
        hint.getStyleClass().add("section-description");

        TableView<InputRow> table = new TableView<>(rows);
        table.setEditable(true);
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setFixedCellSize(40);
        table.setPlaceholder(new Label("No processes yet. Add one below."));
        table.getStyleClass().add("process-table");
        table.prefHeightProperty().bind(javafx.beans.binding.Bindings.size(rows).multiply(40).add(44).add(34));
        table.setMinHeight(150);

        TableColumn<InputRow, String> id = new TableColumn<>("PROCESS");
        id.setSortable(false);
        id.setCellValueFactory(d -> new ReadOnlyStringWrapper("P" + (rows.indexOf(d.getValue()) + 1)));
        table.getColumns().add(id);
        table.getColumns().add(editable("ARRIVAL", r -> r.arrival));
        table.getColumns().add(editable("BURST", r -> r.burst));
        table.getColumns().add(editable("PRIORITY", r -> r.priority));

        for (TextField f : new TextField[]{addArrival, addBurst, addPriority}) {
            f.setPrefWidth(110);
            f.setOnAction(e -> addRow());
        }
        addArrival.setPromptText("Arrival");
        addBurst.setPromptText("Burst");
        addPriority.setPromptText("Priority");

        Button add = new Button("+ Add");
        add.getStyleClass().add("secondary-button");
        add.setOnAction(e -> addRow());
        Button remove = new Button("Remove selected");
        remove.getStyleClass().add("secondary-button");
        remove.setOnAction(e -> {
            InputRow sel = table.getSelectionModel().getSelectedItem();
            if (sel != null) {
                rows.remove(sel);
                table.refresh();
                markCustom();
            }
        });
        Button clear = new Button("Clear");
        clear.getStyleClass().add("secondary-button");
        clear.setOnAction(e -> {
            rows.clear();
            markCustom();
        });
        FlowPane actions = new FlowPane(10, 10, addArrival, addBurst, addPriority, add, remove, clear);
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(12, title, hint, table, actions);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(22));
        return panel;
    }

    private TableColumn<InputRow, Integer> editable(String name,
                                                    java.util.function.Function<InputRow, IntegerProperty> prop) {
        TableColumn<InputRow, Integer> c = new TableColumn<>(name);
        c.setSortable(false);
        c.setCellValueFactory(d -> prop.apply(d.getValue()).asObject());
        c.setCellFactory(col -> new TextFieldTableCell<>(new StringConverter<Integer>() {
            @Override
            public String toString(Integer v) {
                return v == null ? "" : v.toString();
            }

            @Override
            public Integer fromString(String s) {
                try {
                    return Integer.valueOf(s.trim());
                } catch (RuntimeException e) {
                    return null;
                }
            }
        }));
        c.setOnEditCommit(ev -> {
            if (ev.getNewValue() != null) {
                prop.apply(ev.getRowValue()).set(ev.getNewValue());
                markCustom();
            }
            ev.getTableView().refresh();
        });
        return c;
    }

    private void markCustom() {
        loading = true;
        sourceBox.setValue("Custom Input");
        loading = false;
    }

    private void addRow() {
        try {
            rows.add(new InputRow(Integer.parseInt(addArrival.getText().trim()),
                    Integer.parseInt(addBurst.getText().trim()),
                    Integer.parseInt(addPriority.getText().trim())));
            addArrival.clear();
            addBurst.clear();
            addPriority.clear();
            markCustom();
            say("Added P" + rows.size() + ".");
        } catch (NumberFormatException ex) {
            say("Type whole numbers for arrival, burst and priority.");
        }
    }

    private void loadTestCase(int n) {
        loading = true;
        rows.clear();
        if (n == 1) {
            rows.addAll(new InputRow(0, 4, 2), new InputRow(1, 7, 3), new InputRow(3, 2, 1));
            csField.setText("0");
        } else {
            rows.addAll(new InputRow(0, 5, 4), new InputRow(1, 6, 2), new InputRow(4, 4, 3));
            csField.setText("1");
        }
        quantumField.setText("3");
        sourceBox.setValue("Test Case " + n);
        loading = false;
        say("Test Case " + n + " loaded (Q = 3, CS = " + csField.getText() + "). You can change Q and CS.");
    }

    private void say(String text) {
        message.setText(text);
        FadeTransition f = new FadeTransition(Duration.millis(260), message);
        f.setFromValue(0);
        f.setToValue(1);
        f.play();
    }

    // ------------------------------------------------------------ run

    private void runSimulation() {
        int q, cs;
        try {
            q = Integer.parseInt(quantumField.getText().trim());
            cs = Integer.parseInt(csField.getText().trim());
        } catch (NumberFormatException ex) {
            say("Quantum and context switch must be whole numbers.");
            return;
        }
        if (rows.isEmpty()) {
            say("Add at least one process first.");
            return;
        }
        // keeps the existing schedulers from looping forever on impossible values
        boolean bad = q < 1 || cs < 0;
        for (InputRow r : rows) {
            if (r.burst.get() < 1) bad = true;
        }
        if (bad) {
            say("Quantum and every burst must be at least 1, and CS cannot be negative.");
            return;
        }

        List<Engine.Input> in = new ArrayList<>();
        for (InputRow r : rows) {
            in.add(new Engine.Input(r.arrival.get(), r.burst.get(), r.priority.get()));
        }
        String alg = algorithmBox.getValue();
        List<Engine.Run> runs = new ArrayList<>();
        if (!"ACS".equals(alg)) runs.add(Engine.runSjf(in, cs));
        if (!"Preemptive SJF".equals(alg)) runs.add(Engine.runAcs(in, q, cs));

        buildSimulationPage(runs);
        VBox resultsBox = new VBox(new ResultsPage(runs));
        resultsBox.setPadding(new Insets(28, 32, 32, 32));
        pages[2] = wrap(resultsBox);
        stage.getChildren().set(2, pages[2]);
        pages[2].setVisible(false);
        pages[2].setManaged(false);
        hasRun = true;
        navButtons.get(1).setDisable(false);
        navButtons.get(2).setDisable(false);
        currentPage = -1;
        show(1);
        play(true);
    }

    private void buildSimulationPage(List<Engine.Run> runs) {
        stopTimer();
        endTime = 0;
        for (Engine.Run r : runs) endTime = Math.max(endTime, r.endTime);
        time.set(0);
        syncing = true;
        scrubber.setMax(endTime);
        scrubber.setValue(0);
        syncing = false;

        VBox page = new VBox(18);
        page.setPadding(new Insets(28, 32, 32, 32));
        Label title = new Label("Simulation");
        title.getStyleClass().add("page-title");
        Label sub = new Label("Blocks grow as the playhead moves. Drag the slider to jump to any time, "
                + "press Space to play or pause.");
        sub.getStyleClass().add("page-subtitle");
        page.getChildren().addAll(new VBox(6, title, sub), controls());

        List<Node> gantts = new ArrayList<>();
        for (Engine.Run r : runs) {
            gantts.add(new GanttView(r, time, 900));
        }
        VBox ganttPanel = new VBox(20);
        ganttPanel.getStyleClass().add("panel");
        ganttPanel.setPadding(new Insets(20));
        ganttPanel.getChildren().addAll(gantts);
        page.getChildren().add(boardArea(runs));
        page.getChildren().add(ganttPanel);

        int i = 0;
        for (Node n : page.getChildren()) Theme.appear(n, 60 * i++);

        pages[1] = wrap(page);
        stage.getChildren().set(1, pages[1]);
        pages[1].setVisible(false);
        pages[1].setManaged(false);
    }

    /** Live boards for each run; a small switch picks which one is shown. */
    private VBox boardArea(List<Engine.Run> runs) {
        StackPane holder = new StackPane();
        List<Node> boards = new ArrayList<>();
        HBox switcher = new HBox(8);
        switcher.setAlignment(Pos.CENTER_LEFT);
        List<Button> buttons = new ArrayList<>();
        for (int i = 0; i < runs.size(); i++) {
            Node b = new LiveBoard(runs.get(i), time);
            boards.add(b);
            holder.getChildren().add(b);
            b.setVisible(false);
            b.setManaged(false);
            Button btn = new Button(runs.get(i).name.startsWith("ACS") ? "ACS" : "SJF");
            btn.getStyleClass().add("segment-button");
            final int idx = i;
            btn.setOnAction(e -> {
                for (int k = 0; k < boards.size(); k++) {
                    boards.get(k).setVisible(k == idx);
                    boards.get(k).setManaged(k == idx);
                    buttons.get(k).getStyleClass().remove("segment-active");
                }
                btn.getStyleClass().add("segment-active");
                Theme.appear(boards.get(idx), 0);
            });
            buttons.add(btn);
            switcher.getChildren().add(btn);
        }
        int first = runs.size() - 1;
        boards.get(first).setVisible(true);
        boards.get(first).setManaged(true);
        buttons.get(first).getStyleClass().add("segment-active");
        VBox box = new VBox(10);
        if (runs.size() > 1) {
            Label l = new Label("LIVE VIEW");
            l.getStyleClass().add("field-label");
            box.getChildren().add(new HBox(14, l, switcher));
        }
        box.getChildren().add(holder);
        return box;
    }

    private HBox controls() {
        playButton.getStyleClass().add("primary-button");
        playButton.setMinWidth(120);
        playButton.setOnAction(e -> togglePlay());
        Theme.hoverLift(playButton);

        Button restart = new Button("Restart");
        restart.getStyleClass().add("secondary-button");
        restart.setOnAction(e -> {
            time.set(0);
            play(true);
        });
        Button end = new Button("Skip to end");
        end.getStyleClass().add("secondary-button");
        end.setOnAction(e -> {
            pause();
            time.set(endTime);
        });

        speedSlider.setPrefWidth(120);
        speedSlider.getStyleClass().add("time-slider");
        speedSlider.valueProperty().addListener((o, a, b) -> speedLabel.setText(String.format("%.1fx", b.doubleValue())));
        speedLabel.setMinWidth(36);

        clock.getStyleClass().add("clock-badge");
        scrubber.setPrefWidth(260);
        scrubber.getStyleClass().add("time-slider");
        HBox.setHgrow(scrubber, Priority.ALWAYS);
        scrubber.valueProperty().addListener((o, a, b) -> {
            if (!syncing) {
                pause();
                time.set(b.doubleValue());
            }
        });
        time.addListener((o, a, b) -> {
            syncing = true;
            scrubber.setValue(b.doubleValue());
            syncing = false;
            clock.setText("t = " + (int) Math.floor(b.doubleValue() + 1e-9));
            updatePlayButton();
            if (hasRun && b.doubleValue() < endTime) statusText.setText("RUNNING  t=" + (int) Math.floor(b.doubleValue()));
        });

        HBox bar = new HBox(12, playButton, restart, end, scrubber, new Label("Speed"), speedSlider, speedLabel, clock);
        for (Node n : bar.getChildren()) {
            if (n != scrubber && n instanceof Region) ((Region) n).setMinWidth(Region.USE_PREF_SIZE);
        }
        scrubber.setMinWidth(120);
        bar.setAlignment(Pos.CENTER_LEFT);
        bar.getStyleClass().add("panel");
        bar.setPadding(new Insets(14, 18, 14, 18));
        updatePlayButton();
        return bar;
    }

    // ------------------------------------------------------------ playback

    private double speed() {
        return speedSlider.getValue();
    }

    private void togglePlay() {
        if (playing) pause();
        else play(time.get() >= endTime);
    }

    private void play(boolean fromStart) {
        if (fromStart || time.get() >= endTime) time.set(0);
        stopTimer();
        playing = true;
        lastNanos = 0;
        timer = new AnimationTimer() {
            @Override
            public void handle(long now) {
                if (lastNanos == 0) {
                    lastNanos = now;
                    return;
                }
                double dt = (now - lastNanos) / 1e9;
                lastNanos = now;
                double next = time.get() + dt * 2.5 * speed();
                if (next >= endTime) {
                    time.set(endTime);
                    finish();
                } else {
                    time.set(next);
                }
            }
        };
        timer.start();
        updatePlayButton();
        statusText.setText("RUNNING  t=" + (int) time.get());
    }

    private void pause() {
        stopTimer();
        playing = false;
        updatePlayButton();
        if (hasRun) statusText.setText("PAUSED  t=" + (int) Math.floor(time.get() + 1e-9));
    }

    private void finish() {
        stopTimer();
        playing = false;
        updatePlayButton();
        statusText.setText("DONE");
    }

    private void stopTimer() {
        if (timer != null) {
            timer.stop();
            timer = null;
        }
    }

    private void updatePlayButton() {
        if (playing) playButton.setText("Pause");
        else playButton.setText(time.get() >= endTime && endTime > 0 ? "Replay" : "Play");
    }

    public static void main(String[] args) {
        launch(args);
    }
}
