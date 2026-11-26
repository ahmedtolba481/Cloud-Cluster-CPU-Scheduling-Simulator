import javafx.application.Application;
import javafx.beans.binding.Bindings;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.geometry.Insets;
import javafx.geometry.Pos;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.util.ArrayList;
import java.util.List;

public class MainApp extends Application {
    private final ObservableList<Process> processes = FXCollections.observableArrayList();
    private final ComboBox<String> testChoice = new ComboBox<>();
    private final ComboBox<String> algorithmChoice = new ComboBox<>();
    private final TextField quantumField = new TextField("3");
    private final TextField csField = new TextField("0");
    private final TableView<Process> processTable = new TableView<>();
    private Label statusLabel;
    private Label outputBadge;
    private TabPane algorithmResultTabs;

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setLeft(createSidebar());
        root.setTop(createHeader());

        VBox content = new VBox(24);
        content.setPadding(new Insets(30));
        content.getChildren().addAll(createPageTitle(), createOverviewCards(),
                createMainSection(), createOutputSection());

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #0B1120; -fx-background-color: #0B1120;");
        root.setCenter(scrollPane);

        Scene scene = new Scene(root, 1350, 900);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        stage.setTitle("CPU Scheduling Simulator");
        stage.setMinWidth(1100);
        stage.setMinHeight(750);
        stage.setScene(scene);
        stage.show();

        loadTestCase(1);
    }

    private VBox createSidebar() {
        VBox sidebar = new VBox(25);
        sidebar.setPadding(new Insets(28, 18, 25, 18));
        sidebar.setPrefWidth(225);
        sidebar.getStyleClass().add("sidebar");

        Label logo = new Label("CS");
        logo.getStyleClass().add("logo-mark");

        VBox brandText = new VBox(3);
        Label brandName = new Label("NEXUS");
        brandName.getStyleClass().add("brand-name");
        Label brandSubtitle = new Label("CPU SCHEDULER");
        brandSubtitle.getStyleClass().add("brand-subtitle");
        brandText.getChildren().addAll(brandName, brandSubtitle);

        HBox brand = new HBox(12, logo, brandText);
        brand.setAlignment(Pos.CENTER_LEFT);

        Label menuTitle = new Label("MAIN MENU");
        menuTitle.getStyleClass().add("menu-title");

        Button dashboardButton = createNavButton("◈", "Dashboard", true);
        Button simulationButton = createNavButton("▣", "Simulation", false);
        Button resultsButton = createNavButton("▤", "Results", false);

        VBox navigation = new VBox(9, dashboardButton, simulationButton, resultsButton);
        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        Label course = new Label("CS241  •  FALL 2026");
        course.getStyleClass().add("sidebar-footer");

        sidebar.getChildren().addAll(brand, menuTitle, navigation, spacer, course);
        return sidebar;
    }

    private Button createNavButton(String icon, String text, boolean active) {
        Button button = new Button(icon + "     " + text);
        button.setMaxWidth(Double.MAX_VALUE);
        button.setAlignment(Pos.CENTER_LEFT);
        button.getStyleClass().add("nav-button");
        if (active) button.getStyleClass().add("nav-button-active");
        return button;
    }

    private HBox createHeader() {
        Label pageName = new Label("CPU SCHEDULING / DASHBOARD");
        pageName.getStyleClass().add("header-title");

        Label status = new Label("●  SYSTEM READY");
        status.getStyleClass().add("status-label");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(15, pageName, spacer, status);
        header.setAlignment(Pos.CENTER_LEFT);
        header.setPadding(new Insets(18, 30, 18, 30));
        header.getStyleClass().add("top-header");
        return header;
    }

    private VBox createPageTitle() {
        Label title = new Label("Scheduling Dashboard");
        title.getStyleClass().add("page-title");

        Label subtitle = new Label("Configure, execute, and analyze CPU scheduling algorithms.");
        subtitle.getStyleClass().add("page-subtitle");

        return new VBox(8, title, subtitle);
    }

    private HBox createOverviewCards() {
        HBox cards = new HBox(16,
                createInfoCard("01", "SCHEDULING ALGORITHMS", "SJF + ACS", "#8267F5"),
                createInfoCard("02", "ACS ARCHITECTURE", "3 Scheduling Tiers", "#20BFD5"),
                createInfoCard("03", "INPUT OPTIONS", "2 Test Cases + Custom", "#36C995"));
        return cards;
    }

    private VBox createInfoCard(String number, String title, String value, String color) {
        Label numberLabel = new Label(number);
        numberLabel.setStyle("-fx-text-fill: " + color + "; -fx-font-size: 12px; -fx-font-weight: bold;");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("card-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("card-value");

        VBox card = new VBox(12, numberLabel, titleLabel, valueLabel);
        card.getStyleClass().add("info-card");
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private HBox createMainSection() {
        VBox configuration = createConfigurationPanel();
        VBox processPanel = createProcessPanel();
        configuration.setPrefWidth(340);
        HBox.setHgrow(processPanel, Priority.ALWAYS);
        return new HBox(18, configuration, processPanel);
    }

    private VBox createConfigurationPanel() {
        Label title = new Label("Simulation Setup");
        title.getStyleClass().add("section-title");

        Label description = new Label("Choose your input and scheduling settings.");
        description.getStyleClass().add("section-description");

        Label testLabel = createFieldLabel("INPUT SOURCE");
        testChoice.getItems().addAll("Test Case 1", "Test Case 2", "Custom Input");
        testChoice.setValue("Test Case 1");
        testChoice.setMaxWidth(Double.MAX_VALUE);
        testChoice.getStyleClass().add("input-control");
        testChoice.setOnAction(e -> handleTestSelection());

        Label algorithmLabel = createFieldLabel("SCHEDULING ALGORITHM");
        algorithmChoice.getItems().addAll("Preemptive SJF (SRTF)",
                "Adaptive Container Scheduler (ACS)", "Run Both Algorithms");
        algorithmChoice.setValue("Run Both Algorithms");
        algorithmChoice.setMaxWidth(Double.MAX_VALUE);
        algorithmChoice.getStyleClass().add("input-control");

        Label quantumLabel = createFieldLabel("TIME QUANTUM (Q)");
        quantumField.getStyleClass().add("input-control");

        Label csLabel = createFieldLabel("CONTEXT SWITCH (CS)");
        csField.getStyleClass().add("input-control");

        HBox settings = new HBox(12,
                createSmallField(quantumLabel, quantumField),
                createSmallField(csLabel, csField));

        Button runButton = new Button("▶   RUN SIMULATION");
        runButton.setMaxWidth(Double.MAX_VALUE);
        runButton.getStyleClass().add("primary-button");
        runButton.setOnAction(e -> runSimulation());

        statusLabel = new Label("Ready to configure your simulation.");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("status-message");

        VBox panel = new VBox(15, title, description, testLabel, testChoice,
                algorithmLabel, algorithmChoice, settings, runButton, statusLabel);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(23));
        return panel;
    }

    private VBox createSmallField(Label label, TextField field) {
        VBox box = new VBox(8, label, field);
        HBox.setHgrow(box, Priority.ALWAYS);
        return box;
    }

    private Label createFieldLabel(String text) {
        Label label = new Label(text);
        label.getStyleClass().add("field-label");
        return label;
    }

    private VBox createProcessPanel() {
        Label title = new Label("Process Configuration");
        title.getStyleClass().add("section-title");

        Label description = new Label("Processes loaded for the current simulation.");
        description.getStyleClass().add("section-description");

        TableColumn<Process, String> idColumn = new TableColumn<>("PROCESS");
        idColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper("P" + data.getValue().getPid()));

        TableColumn<Process, Integer> arrivalColumn = new TableColumn<>("ARRIVAL");
        arrivalColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getArrivalTime()).asObject());

        TableColumn<Process, Integer> burstColumn = new TableColumn<>("BURST");
        burstColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getBurstTime()).asObject());

        TableColumn<Process, Integer> priorityColumn = new TableColumn<>("PRIORITY");
        priorityColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getPriority()).asObject());

        processTable.getColumns().addAll(idColumn, arrivalColumn, burstColumn, priorityColumn);
        processTable.setItems(processes);
        processTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        processTable.setFixedCellSize(42);
        processTable.prefHeightProperty().bind(Bindings.size(processes).multiply(42).add(45));
        processTable.setPlaceholder(new Label("No processes added yet."));
        processTable.getStyleClass().add("process-table");

        Button addButton = new Button("+ Add Process");
        addButton.getStyleClass().add("secondary-button");
        addButton.setOnAction(e -> addProcess());

        Button removeButton = new Button("Remove Selected");
        removeButton.getStyleClass().add("secondary-button");
        removeButton.setOnAction(e -> {
            Process selected = processTable.getSelectionModel().getSelectedItem();
            if (selected != null) processes.remove(selected);
        });

        HBox actions = new HBox(10, addButton, removeButton);
        VBox panel = new VBox(15, title, description, processTable, actions);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(23));
        return panel;
    }

    private VBox createOutputSection() {
        Label title = new Label("Simulation Results");
        title.getStyleClass().add("section-title");

        outputBadge = new Label("WAITING FOR SIMULATION");
        outputBadge.getStyleClass().add("output-tag");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(10, title, spacer, outputBadge);
        header.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label("Gantt chart, performance metrics, and ACS queue history.");
        description.getStyleClass().add("section-description");

        algorithmResultTabs = new TabPane();
        algorithmResultTabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        algorithmResultTabs.setPrefHeight(470);
        algorithmResultTabs.getTabs().add(new Tab("Results",
                new Label("Run a simulation to display the results here.")));

        VBox panel = new VBox(18, header, description, algorithmResultTabs);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(23));
        return panel;
    }

    private void handleTestSelection() {
        String selected = testChoice.getValue();
        if (selected == null) return;

        if (selected.equals("Test Case 1")) {
            loadTestCase(1);
        } else if (selected.equals("Test Case 2")) {
            loadTestCase(2);
        } else {
            processes.clear();
            quantumField.setText("3");
            csField.setText("0");
            statusLabel.setText("Custom input selected. Add your processes.");
        }
    }

    private void loadTestCase(int number) {
        processes.clear();

        if (number == 1) {
            processes.addAll(new Process(1, 0, 4, 2),
                    new Process(2, 1, 7, 3),
                    new Process(3, 3, 2, 1));
            quantumField.setText("3");
            csField.setText("0");
        } else {
            processes.addAll(new Process(1, 0, 5, 4),
                    new Process(2, 1, 6, 2),
                    new Process(3, 4, 4, 3));
            quantumField.setText("3");
            csField.setText("1");
        }

        statusLabel.setText("Test Case " + number + " loaded successfully.");
    }

    private void addProcess() {
        Dialog<Process> dialog = new Dialog<>();
        dialog.setTitle("Add New Process");
        dialog.setHeaderText("Enter the process information.");

        TextField arrivalField = new TextField();
        TextField burstField = new TextField();
        TextField priorityField = new TextField();

        arrivalField.setPromptText("Arrival time");
        burstField.setPromptText("Burst time");
        priorityField.setPromptText("Priority");

        GridPane form = new GridPane();
        form.setHgap(12);
        form.setVgap(12);
        form.setPadding(new Insets(15));
        form.addRow(0, new Label("Arrival Time:"), arrivalField);
        form.addRow(1, new Label("Burst Time:"), burstField);
        form.addRow(2, new Label("Priority:"), priorityField);

        dialog.getDialogPane().setContent(form);
        dialog.getDialogPane().getButtonTypes().addAll(ButtonType.OK, ButtonType.CANCEL);

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                try {
                    int pid = processes.stream().mapToInt(Process::getPid).max().orElse(0) + 1;
                    int arrival = Integer.parseInt(arrivalField.getText());
                    int burst = Integer.parseInt(burstField.getText());
                    int priority = Integer.parseInt(priorityField.getText());

                    if (arrival < 0 || burst <= 0) {
                        showAlert("Invalid process", "Arrival must be non-negative and burst must be positive.");
                        return null;
                    }
                    return new Process(pid, arrival, burst, priority);
                } catch (NumberFormatException ex) {
                    showAlert("Invalid input", "Please enter valid integer values.");
                    return null;
                }
            }
            return null;
        });

        dialog.showAndWait().ifPresent(processes::add);
    }

    private void runSimulation() {
        if (processes.isEmpty()) {
            showAlert("No processes", "Please add at least one process.");
            return;
        }

        try {
            int quantum = Integer.parseInt(quantumField.getText());
            int cs = Integer.parseInt(csField.getText());

            if (quantum <= 0 || cs < 0) {
                showAlert("Invalid settings", "Quantum must be positive and context switch cannot be negative.");
                return;
            }

            String selectedAlgorithm = algorithmChoice.getValue();
            List<Result> results = new ArrayList<>();

            if (selectedAlgorithm.equals("Preemptive SJF (SRTF)") ||
                    selectedAlgorithm.equals("Run Both Algorithms")) {
                SJF sjf = new SJF();
                results.add(sjf.run(processes, cs));
            }

            if (selectedAlgorithm.equals("Adaptive Container Scheduler (ACS)") ||
                    selectedAlgorithm.equals("Run Both Algorithms")) {
                ACS acs = new ACS(quantum, cs);
                results.add(acs.run(processes));
            }

            showResults(results);
            statusLabel.setText("Simulation completed successfully.");
            outputBadge.setText("SIMULATION COMPLETED");

        } catch (NumberFormatException ex) {
            showAlert("Invalid settings", "Please enter valid integer values for Q and CS.");
        } catch (Exception ex) {
            showAlert("Simulation error", ex.getMessage());
            ex.printStackTrace();
        }
    }

    private void showResults(List<Result> results) {
        algorithmResultTabs.getTabs().clear();

        for (Result result : results) {
            Tab tab = new Tab(result.getAlgorithmName());
            tab.setContent(createResultView(result));
            algorithmResultTabs.getTabs().add(tab);
        }
    }

    private VBox createResultView(Result result) {
        List<Process> finishedProcesses = result.getProcesses();

        double totalWT = 0;
        double totalTAT = 0;
        double totalRT = 0;
        int totalBurst = 0;
        int finishTime = 0;

        for (Process p : finishedProcesses) {
            totalWT += Metrics.calculateWT(p);
            totalTAT += Metrics.calculateTAT(p);
            totalRT += Metrics.calculateRT(p);
            totalBurst += p.getBurstTime();
            finishTime = Math.max(finishTime, p.getCompletionTime());
        }

        int count = finishedProcesses.size();
        double avgWT = totalWT / count;
        double avgTAT = totalTAT / count;
        double avgRT = totalRT / count;
        double utilization = finishTime == 0 ? 0 : totalBurst * 100.0 / finishTime;

        HBox summaryCards = new HBox(12,
                createSummaryCard("AVERAGE WAITING TIME", String.format("%.2f", avgWT), "summary-purple"),
                createSummaryCard("AVERAGE TURNAROUND", String.format("%.2f", avgTAT), "summary-blue"),
                createSummaryCard("AVERAGE RESPONSE", String.format("%.2f", avgRT), "summary-cyan"),
                createSummaryCard("CPU UTILIZATION", String.format("%.1f%%", utilization), "summary-green"));

        TabPane detailTabs = new TabPane();
        detailTabs.getTabs().add(new Tab("Gantt Chart", createGanttView(result)));
        detailTabs.getTabs().add(new Tab("Process Metrics", createMetricsTable(finishedProcesses)));

        if (result.getAlgorithmName().equals("ACS")) {
            detailTabs.getTabs().add(new Tab("ACS Queue History", createQueueView(result)));
        }

        VBox view = new VBox(18, summaryCards, detailTabs);
        view.setPadding(new Insets(15));
        return view;
    }

    private VBox createSummaryCard(String title, String value, String styleClass) {
        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("summary-title");

        Label valueLabel = new Label(value);
        valueLabel.getStyleClass().add("summary-value");

        VBox card = new VBox(12, titleLabel, valueLabel);
        card.getStyleClass().addAll("summary-card", styleClass);
        HBox.setHgrow(card, Priority.ALWAYS);
        return card;
    }

    private ScrollPane createGanttView(Result result) {
        HBox chart = new HBox(7);
        chart.setAlignment(Pos.CENTER_LEFT);
        chart.setPadding(new Insets(25));

        for (Result.GanttSegment segment : result.getGanttChart()) {
            int duration = segment.getEndTime() - segment.getStartTime();

            Label name = new Label(segment.getLabel());
            name.getStyleClass().add("gantt-name");

            Label interval = new Label(segment.getStartTime() + " - " + segment.getEndTime());
            interval.getStyleClass().add("gantt-time");

            Label length = new Label(duration + (duration == 1 ? " unit" : " units"));
            length.getStyleClass().add("gantt-time");

            VBox block = new VBox(9, name, interval, length);
            block.setAlignment(Pos.CENTER);
            block.setPrefWidth(Math.max(85, duration * 65));
            block.setMinWidth(Math.max(85, duration * 65));

            if (segment.getLabel().equals("CS")) {
                block.getStyleClass().add("gantt-switch");
            } else if (segment.getLabel().equals("IDLE")) {
                block.getStyleClass().add("gantt-idle");
            } else {
                block.getStyleClass().add("gantt-process");
            }

            chart.getChildren().add(block);
        }

        if (result.getGanttChart().isEmpty()) {
            chart.getChildren().add(new Label("No execution timeline available."));
        }

        ScrollPane scroll = new ScrollPane(chart);
        scroll.setFitToHeight(true);
        scroll.setFitToWidth(false);
        scroll.setPannable(true);
        scroll.getStyleClass().add("gantt-scroll");
        return scroll;
    }

    private TableView<Process> createMetricsTable(List<Process> resultProcesses) {
        TableView<Process> table = new TableView<>();
        table.setItems(FXCollections.observableArrayList(resultProcesses));
        table.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        table.setPlaceholder(new Label("No process results."));

        TableColumn<Process, String> idColumn = new TableColumn<>("PROCESS");
        idColumn.setCellValueFactory(data ->
                new ReadOnlyStringWrapper("P" + data.getValue().getPid()));

        TableColumn<Process, Integer> atColumn = new TableColumn<>("AT");
        atColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getArrivalTime()).asObject());

        TableColumn<Process, Integer> btColumn = new TableColumn<>("BT");
        btColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getBurstTime()).asObject());

        TableColumn<Process, Integer> ctColumn = new TableColumn<>("CT");
        ctColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getCompletionTime()).asObject());

        TableColumn<Process, Integer> tatColumn = new TableColumn<>("TAT");
        tatColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(Metrics.calculateTAT(data.getValue())).asObject());

        TableColumn<Process, Integer> wtColumn = new TableColumn<>("WT");
        wtColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(Metrics.calculateWT(data.getValue())).asObject());

        TableColumn<Process, Integer> rtColumn = new TableColumn<>("RT");
        rtColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(Metrics.calculateRT(data.getValue())).asObject());

        table.getColumns().addAll(idColumn, atColumn, btColumn, ctColumn, tatColumn, wtColumn, rtColumn);
        table.getStyleClass().add("process-table");
        return table;
    }

    private TextArea createQueueView(Result result) {
        TextArea queueArea = new TextArea();
        queueArea.setEditable(false);
        queueArea.setWrapText(false);
        queueArea.setText(String.join("\n\n", result.getQueueHistory()));
        queueArea.getStyleClass().add("queue-history");
        return queueArea;
    }

    private void showAlert(String title, String message) {
        Alert alert = new Alert(Alert.AlertType.ERROR);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.showAndWait();
    }

    public static void main(String[] args) {
        launch(args);
    }
}