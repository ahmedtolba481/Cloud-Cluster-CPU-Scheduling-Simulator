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

public class MainApp extends Application {

    private final ObservableList<Process> processes = FXCollections.observableArrayList();
    private final ComboBox<String> testChoice = new ComboBox<>();
    private final ComboBox<String> algorithmChoice = new ComboBox<>();
    private final TextField quantumField = new TextField("3");
    private final TextField csField = new TextField("0");
    private final TableView<Process> processTable = new TableView<>();
    private Label statusLabel;

    @Override
    public void start(Stage stage) {
        BorderPane root = new BorderPane();
        root.setLeft(createSidebar());
        root.setTop(createHeader());

        VBox content = new VBox(24);
        content.setPadding(new Insets(30));
        content.getChildren().addAll(
                createPageTitle(),
                createOverviewCards(),
                createMainSection(),
                createOutputSection()
        );

        ScrollPane scrollPane = new ScrollPane(content);
        scrollPane.setFitToWidth(true);
        scrollPane.setStyle("-fx-background: #0B1120; -fx-background-color: #0B1120;");

        root.setCenter(scrollPane);

        Scene scene = new Scene(root, 1250, 850);
        scene.getStylesheets().add(getClass().getResource("/style.css").toExternalForm());

        stage.setTitle("CPU Scheduling Simulator");
        stage.setMinWidth(1050);
        stage.setMinHeight(700);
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

        if (active) {
            button.getStyleClass().add("nav-button-active");
        }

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

        Label subtitle = new Label(
                "Configure, execute, and analyze CPU scheduling algorithms."
        );
        subtitle.getStyleClass().add("page-subtitle");

        return new VBox(8, title, subtitle);
    }

    private HBox createOverviewCards() {
        HBox cards = new HBox(16);
        cards.getChildren().addAll(
                createInfoCard("01", "SCHEDULING ALGORITHMS", "SJF + ACS", "#8267F5"),
                createInfoCard("02", "ACS ARCHITECTURE", "3 Scheduling Tiers", "#20BFD5"),
                createInfoCard("03", "INPUT OPTIONS", "2 Test Cases + Custom", "#36C995")
        );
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

        algorithmChoice.getItems().addAll(
                "Preemptive SJF (SRTF)",
                "Adaptive Container Scheduler (ACS)",
                "Run Both Algorithms"
        );

        algorithmChoice.setValue("Run Both Algorithms");
        algorithmChoice.setMaxWidth(Double.MAX_VALUE);
        algorithmChoice.getStyleClass().add("input-control");

        Label quantumLabel = createFieldLabel("TIME QUANTUM (Q)");
        quantumField.setPromptText("Enter quantum");
        quantumField.getStyleClass().add("input-control");

        Label csLabel = createFieldLabel("CONTEXT SWITCH (CS)");
        csField.setPromptText("Enter context switch");
        csField.getStyleClass().add("input-control");

        HBox settings = new HBox(
                12,
                createSmallField(quantumLabel, quantumField),
                createSmallField(csLabel, csField)
        );

        Button runButton = new Button("▶   RUN SIMULATION");
        runButton.setMaxWidth(Double.MAX_VALUE);
        runButton.getStyleClass().add("primary-button");

        runButton.setOnAction(e ->
                statusLabel.setText("Configuration ready. Scheduling engine connection is next.")
        );

        statusLabel = new Label("Ready to configure your simulation.");
        statusLabel.setWrapText(true);
        statusLabel.getStyleClass().add("status-message");

        VBox panel = new VBox(
                15,
                title, description,
                testLabel, testChoice,
                algorithmLabel, algorithmChoice,
                settings,
                runButton,
                statusLabel
        );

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
                new ReadOnlyStringWrapper("P" + data.getValue().getPid())
        );

        TableColumn<Process, Integer> arrivalColumn = new TableColumn<>("ARRIVAL");
        arrivalColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getArrivalTime()).asObject()
        );

        TableColumn<Process, Integer> burstColumn = new TableColumn<>("BURST");
        burstColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getBurstTime()).asObject()
        );

        TableColumn<Process, Integer> priorityColumn = new TableColumn<>("PRIORITY");
        priorityColumn.setCellValueFactory(data ->
                new ReadOnlyIntegerWrapper(data.getValue().getPriority()).asObject()
        );

        processTable.getColumns().addAll(
                idColumn, arrivalColumn, burstColumn, priorityColumn
        );

        processTable.setItems(processes);
        processTable.setColumnResizePolicy(TableView.CONSTRAINED_RESIZE_POLICY);
        processTable.setFixedCellSize(42);
        processTable.prefHeightProperty().bind(
                Bindings.size(processes).multiply(42).add(45)
        );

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
        actions.setAlignment(Pos.CENTER_LEFT);

        VBox panel = new VBox(15, title, description, processTable, actions);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(23));

        return panel;
    }

    private VBox createOutputSection() {
        Label title = new Label("Simulation Results");
        title.getStyleClass().add("section-title");

        Label badge = new Label("WAITING FOR SIMULATION");
        badge.getStyleClass().add("output-tag");

        Region spacer = new Region();
        HBox.setHgrow(spacer, Priority.ALWAYS);

        HBox header = new HBox(10, title, spacer, badge);
        header.setAlignment(Pos.CENTER_LEFT);

        Label description = new Label(
                "Your simulation data will be displayed here."
        );
        description.getStyleClass().add("section-description");

        HBox cards = new HBox(15,
                createOutputTile("01", "GANTT CHART", "Process execution timeline"),
                createOutputTile("02", "PERFORMANCE", "WT, TAT, RT and CPU utilization"),
                createOutputTile("03", "ACS QUEUES", "Tier movements and aging history")
        );

        VBox panel = new VBox(18, header, description, cards);
        panel.getStyleClass().add("panel");
        panel.setPadding(new Insets(23));

        return panel;
    }

    private VBox createOutputTile(String number, String title, String description) {
        Label numberLabel = new Label(number);
        numberLabel.getStyleClass().add("output-number");

        Label titleLabel = new Label(title);
        titleLabel.getStyleClass().add("output-tile-title");

        Label descriptionLabel = new Label(description);
        descriptionLabel.getStyleClass().add("output-tile-description");
        descriptionLabel.setWrapText(true);

        VBox tile = new VBox(12, numberLabel, titleLabel, descriptionLabel);
        tile.getStyleClass().add("output-tile");
        HBox.setHgrow(tile, Priority.ALWAYS);

        return tile;
    }

    private void handleTestSelection() {
        String selected = testChoice.getValue();

        if (selected.equals("Test Case 1")) {
            loadTestCase(1);
        } else if (selected.equals("Test Case 2")) {
            loadTestCase(2);
        } else {
            processes.clear();
            statusLabel.setText("Custom input selected. Use Add Process to create your processes.");
        }
    }

    private void loadTestCase(int number) {
        processes.clear();

        if (number == 1) {
            processes.addAll(
                    new Process(1, 0, 4, 2),
                    new Process(2, 1, 7, 3),
                    new Process(3, 3, 2, 1)
            );
            quantumField.setText("3");
            csField.setText("0");
        } else {
            processes.addAll(
                    new Process(1, 0, 5, 4),
                    new Process(2, 1, 6, 2),
                    new Process(3, 4, 4, 3)
            );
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
        dialog.getDialogPane().getButtonTypes().addAll(
                ButtonType.OK, ButtonType.CANCEL
        );

        dialog.setResultConverter(button -> {
            if (button == ButtonType.OK) {
                int pid = processes.stream()
                        .mapToInt(Process::getPid)
                        .max()
                        .orElse(0) + 1;

                return new Process(
                        pid,
                        Integer.parseInt(arrivalField.getText()),
                        Integer.parseInt(burstField.getText()),
                        Integer.parseInt(priorityField.getText())
                );
            }
            return null;
        });

        dialog.showAndWait().ifPresent(processes::add);
    }

    public static void main(String[] args) {
        launch(args);
    }
}