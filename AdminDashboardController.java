package gcreviewyadmin;

import javafx.beans.property.SimpleStringProperty;
import javafx.collections.*;
import javafx.concurrent.Task;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;
import java.util.List;

public class AdminDashboardController {

    private final Stage stage;

    private Label statStudents, statFC, statFiles;
    private Label ovStudents, ovFC, ovFiles;

    private TableView<ObservableList<String>> studentTable;
    private TableView<ObservableList<String>> fcTable;
    private TableView<ObservableList<String>> fileTable;

    private TextField studentSearch, fcSearch, fileSearch;

    public AdminDashboardController(Stage stage) {
        this.stage = stage;
    }

    // ════════════════════════════════════════════════════════
    //  BUILD SCENE
    // ════════════════════════════════════════════════════════
    public Scene buildScene() {
        VBox sidebar = buildSidebar();

        VBox overviewContent = buildOverviewTab();
        VBox studentContent  = buildStudentTab();
        VBox fcContent       = buildFCTab();
        VBox fileContent     = buildFileTab();

        TabPane tabs = new TabPane();
        tabs.setTabClosingPolicy(TabPane.TabClosingPolicy.UNAVAILABLE);
        tabs.setStyle("-fx-open-tab-animation: NONE; -fx-close-tab-animation: NONE;");

        Tab overviewTab = new Tab("  Overview  ",   overviewContent);
        Tab studentTab  = new Tab("  Students  ",   studentContent);
        Tab fcTab       = new Tab("  Flashcards  ", fcContent);
        Tab fileTab     = new Tab("  Files  ",      fileContent);

        tabs.getTabs().addAll(overviewTab, studentTab, fcTab, fileTab);

        tabs.getSelectionModel().selectedItemProperty().addListener((obs, old, now) -> {
            if (now == overviewTab) loadStats();
            if (now == studentTab)  loadStudents("");
            if (now == fcTab)       loadFCSets("");
            if (now == fileTab)     loadFiles("");
        });

        HBox root = new HBox(0, sidebar, tabs);
        HBox.setHgrow(tabs, Priority.ALWAYS);
        loadStats();
        return new Scene(root, 1180, 740);
    }

    // ════════════════════════════════════════════════════════
    //  SIDEBAR
    // ════════════════════════════════════════════════════════
    private VBox buildSidebar() {
        VBox sb = new VBox(0);
        sb.setPrefWidth(215); sb.setMinWidth(215);
        sb.setStyle(
            "-fx-background-color: linear-gradient(to bottom, #0f3d22, #1a6b3c);" +
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.22), 12, 0, 3, 0);"
        );

        VBox logoBox = new VBox(3);
        logoBox.setPadding(new Insets(22, 18, 16, 18));
        logoBox.setStyle("-fx-border-color: rgba(255,255,255,0.10); -fx-border-width: 0 0 1 0;");
        Label logoMain = new Label("GCReviewy");
        logoMain.setStyle("-fx-text-fill: white; -fx-font-size: 19; -fx-font-weight: bold;");
        Label logoSub = new Label("Admin Panel");
        logoSub.setStyle("-fx-text-fill: rgba(255,255,255,0.42); -fx-font-size: 11;");
        logoBox.getChildren().addAll(logoMain, logoSub);

        VBox badgeBox = new VBox(3);
        badgeBox.setPadding(new Insets(14, 18, 14, 18));
        badgeBox.setStyle("-fx-border-color: rgba(255,255,255,0.10); -fx-border-width: 0 0 1 0;");
        Label role    = new Label("Administrator");
        role.setStyle("-fx-text-fill: #f5c050; -fx-font-size: 13; -fx-font-weight: bold;");
        Label college = new Label("Gordon College");
        college.setStyle("-fx-text-fill: rgba(255,255,255,0.40); -fx-font-size: 10.5;");
        badgeBox.getChildren().addAll(role, college);

        VBox statsBox = new VBox(14);
        statsBox.setPadding(new Insets(20, 18, 18, 18));
        VBox.setVgrow(statsBox, Priority.ALWAYS);
        Label statsTitle = new Label("LIVE OVERVIEW");
        statsTitle.setStyle("-fx-text-fill: rgba(255,255,255,0.28); -fx-font-size: 9.5; -fx-font-weight: bold;");
        statStudents = sidebarStat("Total Students", "—");
        statFC       = sidebarStat("Flashcard Sets", "—");
        statFiles    = sidebarStat("Uploaded Files",  "—");
        statsBox.getChildren().addAll(statsTitle, statStudents, statFC, statFiles);

        Region spacer = new Region();
        VBox.setVgrow(spacer, Priority.ALWAYS);

        VBox footerBox = new VBox();
        footerBox.setPadding(new Insets(12, 11, 14, 11));
        footerBox.setStyle("-fx-border-color: rgba(255,255,255,0.10); -fx-border-width: 1 0 0 0;");
        Button logoutBtn = new Button("Log Out");
        logoutBtn.setMaxWidth(Double.MAX_VALUE);
        logoutBtn.setStyle(
            "-fx-background-color: rgba(255,255,255,0.08);" +
            "-fx-text-fill: rgba(255,255,255,0.65);" +
            "-fx-border-color: rgba(255,255,255,0.14);" +
            "-fx-border-radius: 9; -fx-background-radius: 9;" +
            "-fx-font-size: 13; -fx-cursor: hand; -fx-padding: 9 0 9 0;"
        );
        logoutBtn.setOnAction(e -> {
            AdminLoginController login = new AdminLoginController(stage);
            stage.setScene(login.buildScene());
            stage.setTitle("GCReviewy Admin — Login");
        });
        footerBox.getChildren().add(logoutBtn);

        sb.getChildren().addAll(logoBox, badgeBox, statsBox, spacer, footerBox);
        return sb;
    }

    // ════════════════════════════════════════════════════════
    //  OVERVIEW TAB
    // ════════════════════════════════════════════════════════
    private VBox buildOverviewTab() {
        VBox page = new VBox(22);
        page.setPadding(new Insets(28));
        page.setStyle("-fx-background-color: #f0f4f0;");

        Label pageTitle = new Label("System Overview");
        pageTitle.setStyle("-fx-font-size: 20; -fx-font-weight: bold; -fx-text-fill: #1a2318;");

        HBox cardsRow = new HBox(14);
        ovStudents   = new Label("—");
        ovFC         = new Label("—");
        ovFiles      = new Label("—");
        Label ovSub  = new Label("12");

        VBox c1 = buildStatCard("👥", "#e8f5ee", "Total Students",   ovStudents);
        VBox c2 = buildStatCard("🃏", "#fef3c7", "Flashcard Sets",   ovFC);
        VBox c3 = buildStatCard("📁", "#ede9fe", "Uploaded Files",   ovFiles);
        VBox c4 = buildStatCard("📚", "#dbeafe", "Subjects Tracked", ovSub);
        for (VBox c : new VBox[]{c1,c2,c3,c4}) HBox.setHgrow(c, Priority.ALWAYS);
        cardsRow.getChildren().addAll(c1, c2, c3, c4);

        VBox banner = new VBox(6);
        banner.setPadding(new Insets(22, 26, 22, 26));
        banner.setStyle(
            "-fx-background-color: linear-gradient(to right, #0f3d22, #1a6b3c, #22883f);" +
            "-fx-background-radius: 16;"
        );
        Label b1 = new Label("Welcome to the GCReviewy Admin Panel");
        b1.setStyle("-fx-text-fill: white; -fx-font-size: 17; -fx-font-weight: bold;");
        Label b2 = new Label("Full control over all student accounts, flashcard sets, and uploaded files.");
        b2.setStyle("-fx-text-fill: rgba(255,255,255,0.75); -fx-font-size: 13;");
        Label b3 = new Label("Navigate using the tabs above. All changes are permanent.");
        b3.setStyle("-fx-text-fill: rgba(255,255,255,0.50); -fx-font-size: 12;");
        banner.getChildren().addAll(b1, b2, b3);

        HBox guideRow = new HBox(14);
        VBox g1 = guideCard("👥  Students",
            "View all registered students.\nSearch by name, ID, course, or block.\nDelete accounts if needed.");
        VBox g2 = guideCard("🃏  Flashcards",
            "View every flashcard set.\nSee visibility (public or private).\nDelete any set.");
        VBox g3 = guideCard("📁  Files",
            "View all uploaded files.\nSee file size, subject, and uploader.\nDelete file records.");
        for (VBox g : new VBox[]{g1,g2,g3}) HBox.setHgrow(g, Priority.ALWAYS);
        guideRow.getChildren().addAll(g1, g2, g3);

        page.getChildren().addAll(pageTitle, cardsRow, banner, guideRow);
        return page;
    }

    // ════════════════════════════════════════════════════════
    //  STUDENTS TAB
    //  Columns: ID, First Name, Last Name, Course, Block, Registered
    //  Year Level REMOVED — matches the new users table
    // ════════════════════════════════════════════════════════
    private VBox buildStudentTab() {
        VBox page = new VBox(14);
        page.setPadding(new Insets(22));
        page.setStyle("-fx-background-color: #f0f4f0;");

        HBox toolbar = new HBox(9);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("All Students");
        title.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #1a2318;");
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        studentSearch = searchField("Search by name, ID, course, block…");
        Button searchBtn  = greenBtn("Search");
        Button refreshBtn = grayBtn("Refresh");
        searchBtn.setOnAction(e  -> loadStudents(studentSearch.getText()));
        studentSearch.setOnAction(e -> loadStudents(studentSearch.getText()));
        refreshBtn.setOnAction(e  -> { studentSearch.clear(); loadStudents(""); });
        toolbar.getChildren().addAll(title, spacer, studentSearch, searchBtn, refreshBtn);

        studentTable = new TableView<>();
        studentTable.setPlaceholder(new Label("No students found."));
        VBox.setVgrow(studentTable, Priority.ALWAYS);
        styleTable(studentTable);

        // ── COLUMNS — Year Level removed ─────────────────────
        String[] headers    = {"Student ID","First Name","Last Name","Course","Block","Registered"};
        double[] prefWidths = {120, 140, 150, 120, 110, 130};

        for (int i = 0; i < headers.length; i++) {
            final int col = i;
            TableColumn<ObservableList<String>, String> tc = new TableColumn<>(headers[i]);
            tc.setCellValueFactory(data -> new SimpleStringProperty(
                col < data.getValue().size() ? data.getValue().get(col) : ""
            ));
            tc.setPrefWidth(prefWidths[i]);
            studentTable.getColumns().add(tc);
        }

        // ── DELETE column — button built fresh in updateItem ──
        TableColumn<ObservableList<String>, Void> actionCol = new TableColumn<>("Action");
        actionCol.setPrefWidth(100);
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                Button btn = makeDeleteBtn();
                btn.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx < 0 || idx >= getTableView().getItems().size()) return;
                    ObservableList<String> row = getTableView().getItems().get(idx);
                    String sid  = row.get(0);
                    String name = row.get(1) + " " + row.get(2);
                    confirmThenRun(
                        "Delete student " + name + " (ID: " + sid + ")?\n\n"
                      + "All their flashcards and files will also be deleted.",
                        () -> runBg(
                            () -> AdminService.deleteStudent(sid),
                            ok -> {
                                if (ok) {
                                    showInfo("Student deleted successfully.");
                                    loadStudents(studentSearch.getText().trim());
                                    loadStats();
                                } else showInfo("Failed to delete student.");
                            }
                        )
                    );
                });
                setGraphic(btn);
            }
        });
        studentTable.getColumns().add(actionCol);

        page.getChildren().addAll(toolbar, studentTable);
        return page;
    }

    // ════════════════════════════════════════════════════════
    //  FLASHCARDS TAB
    // ════════════════════════════════════════════════════════
    private VBox buildFCTab() {
        VBox page = new VBox(14);
        page.setPadding(new Insets(22));
        page.setStyle("-fx-background-color: #f0f4f0;");

        HBox toolbar = new HBox(9);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("All Flashcard Sets");
        title.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #1a2318;");
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        fcSearch = searchField("Search by title, subject, owner…");
        Button searchBtn  = greenBtn("Search");
        Button refreshBtn = grayBtn("Refresh");
        searchBtn.setOnAction(e  -> loadFCSets(fcSearch.getText()));
        fcSearch.setOnAction(e   -> loadFCSets(fcSearch.getText()));
        refreshBtn.setOnAction(e -> { fcSearch.clear(); loadFCSets(""); });
        toolbar.getChildren().addAll(title, spacer, fcSearch, searchBtn, refreshBtn);

        fcTable = new TableView<>();
        fcTable.setPlaceholder(new Label("No flashcard sets found."));
        VBox.setVgrow(fcTable, Priority.ALWAYS);
        styleTable(fcTable);

        String[] headers    = {"ID","Title","Subject","Owner","Visibility","Cards","Date","Course · Block"};
        double[] prefWidths = {50, 180, 150, 140, 90, 60, 100, 130};

        for (int i = 0; i < headers.length; i++) {
            final int col = i;
            TableColumn<ObservableList<String>, String> tc = new TableColumn<>(headers[i]);
            tc.setCellValueFactory(data -> new SimpleStringProperty(
                col < data.getValue().size() ? data.getValue().get(col) : ""
            ));
            tc.setPrefWidth(prefWidths[i]);
            if (headers[i].equals("Visibility")) {
                tc.setCellFactory(c -> new TableCell<>() {
                    @Override protected void updateItem(String val, boolean empty) {
                        super.updateItem(val, empty);
                        setText(empty || val == null ? "" : val);
                        setStyle((!empty && val != null)
                            ? (val.equals("public")
                                ? "-fx-text-fill: #065f46; -fx-font-weight: bold;"
                                : "-fx-text-fill: #92400e; -fx-font-weight: bold;")
                            : "");
                    }
                });
            }
            fcTable.getColumns().add(tc);
        }

        TableColumn<ObservableList<String>, Void> actionCol = new TableColumn<>("Action");
        actionCol.setPrefWidth(100);
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                Button btn = makeDeleteBtn();
                btn.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx < 0 || idx >= getTableView().getItems().size()) return;
                    ObservableList<String> row = getTableView().getItems().get(idx);
                    int    id      = Integer.parseInt(row.get(0));
                    String fcTitle = row.get(1);
                    confirmThenRun(
                        "Delete flashcard set \"" + fcTitle + "\"?\n"
                      + "All cards inside will also be deleted.",
                        () -> runBg(
                            () -> AdminService.deleteFCSet(id),
                            ok -> {
                                if (ok) {
                                    showInfo("Flashcard set deleted.");
                                    loadFCSets(fcSearch.getText().trim());
                                    loadStats();
                                } else showInfo("Failed to delete.");
                            }
                        )
                    );
                });
                setGraphic(btn);
            }
        });
        fcTable.getColumns().add(actionCol);

        page.getChildren().addAll(toolbar, fcTable);
        return page;
    }

    // ════════════════════════════════════════════════════════
    //  FILES TAB
    // ════════════════════════════════════════════════════════
    private VBox buildFileTab() {
        VBox page = new VBox(14);
        page.setPadding(new Insets(22));
        page.setStyle("-fx-background-color: #f0f4f0;");

        HBox toolbar = new HBox(9);
        toolbar.setAlignment(Pos.CENTER_LEFT);
        Label title = new Label("All Uploaded Files");
        title.setStyle("-fx-font-size: 17; -fx-font-weight: bold; -fx-text-fill: #1a2318;");
        Region spacer = new Region(); HBox.setHgrow(spacer, Priority.ALWAYS);
        fileSearch = searchField("Search by filename, subject, owner…");
        Button searchBtn  = greenBtn("Search");
        Button refreshBtn = grayBtn("Refresh");
        searchBtn.setOnAction(e  -> loadFiles(fileSearch.getText()));
        fileSearch.setOnAction(e -> loadFiles(fileSearch.getText()));
        refreshBtn.setOnAction(e -> { fileSearch.clear(); loadFiles(""); });
        toolbar.getChildren().addAll(title, spacer, fileSearch, searchBtn, refreshBtn);

        fileTable = new TableView<>();
        fileTable.setPlaceholder(new Label("No files found."));
        VBox.setVgrow(fileTable, Priority.ALWAYS);
        styleTable(fileTable);

        String[] headers    = {"ID","File Name","Size","Subject","Owner","Visibility","Date","Course · Block"};
        double[] prefWidths = {50, 200, 70, 150, 140, 80, 100, 130};

        for (int i = 0; i < headers.length; i++) {
            final int col = i;
            TableColumn<ObservableList<String>, String> tc = new TableColumn<>(headers[i]);
            tc.setCellValueFactory(data -> new SimpleStringProperty(
                col < data.getValue().size() ? data.getValue().get(col) : ""
            ));
            tc.setPrefWidth(prefWidths[i]);
            if (headers[i].equals("Visibility")) {
                tc.setCellFactory(c -> new TableCell<>() {
                    @Override protected void updateItem(String val, boolean empty) {
                        super.updateItem(val, empty);
                        setText(empty || val == null ? "" : val);
                        setStyle((!empty && val != null)
                            ? (val.equals("public")
                                ? "-fx-text-fill: #065f46; -fx-font-weight: bold;"
                                : "-fx-text-fill: #92400e; -fx-font-weight: bold;")
                            : "");
                    }
                });
            }
            fileTable.getColumns().add(tc);
        }

        TableColumn<ObservableList<String>, Void> actionCol = new TableColumn<>("Action");
        actionCol.setPrefWidth(100);
        actionCol.setCellFactory(col -> new TableCell<>() {
            @Override
            protected void updateItem(Void v, boolean empty) {
                super.updateItem(v, empty);
                if (empty) { setGraphic(null); return; }
                Button btn = makeDeleteBtn();
                btn.setOnAction(e -> {
                    int idx = getIndex();
                    if (idx < 0 || idx >= getTableView().getItems().size()) return;
                    ObservableList<String> row = getTableView().getItems().get(idx);
                    int    id    = Integer.parseInt(row.get(0));
                    String fname = row.get(1);
                    confirmThenRun(
                        "Delete file record for \"" + fname + "\"?\n"
                      + "This removes the database record only.",
                        () -> runBg(
                            () -> AdminService.deleteFile(id),
                            ok -> {
                                if (ok) {
                                    showInfo("File record deleted.");
                                    loadFiles(fileSearch.getText().trim());
                                    loadStats();
                                } else showInfo("Failed to delete.");
                            }
                        )
                    );
                });
                setGraphic(btn);
            }
        });
        fileTable.getColumns().add(actionCol);

        page.getChildren().addAll(toolbar, fileTable);
        return page;
    }

    // ════════════════════════════════════════════════════════
    //  DATA LOADERS
    // ════════════════════════════════════════════════════════
    private void loadStats() {
        runBg(AdminService::getStats, s -> {
            updateSidebarLabel(statStudents, String.valueOf(s[0]));
            updateSidebarLabel(statFC,       String.valueOf(s[1]));
            updateSidebarLabel(statFiles,    String.valueOf(s[2]));
            if (ovStudents != null) ovStudents.setText(String.valueOf(s[0]));
            if (ovFC       != null) ovFC.setText(String.valueOf(s[1]));
            if (ovFiles    != null) ovFiles.setText(String.valueOf(s[2]));
        });
    }

    private void loadStudents(String kw) {
        runBg(() -> AdminService.searchStudents(kw), list -> fillTable(studentTable, list));
    }

    private void loadFCSets(String kw) {
        runBg(() -> AdminService.getAllFCSets(kw), list -> fillTable(fcTable, list));
    }

    private void loadFiles(String kw) {
        runBg(() -> AdminService.getAllFiles(kw), list -> fillTable(fileTable, list));
    }

    private void fillTable(TableView<ObservableList<String>> table, List<String[]> data) {
        ObservableList<ObservableList<String>> rows = FXCollections.observableArrayList();
        for (String[] row : data) rows.add(FXCollections.observableArrayList(row));
        table.setItems(rows);
    }

    // ════════════════════════════════════════════════════════
    //  BACKGROUND TASK RUNNER
    // ════════════════════════════════════════════════════════
    private <T> void runBg(java.util.concurrent.Callable<T> work,
                           java.util.function.Consumer<T> onDone) {
        Task<T> task = new Task<>() {
            @Override protected T call() throws Exception { return work.call(); }
        };
        task.setOnSucceeded(e -> onDone.accept(task.getValue()));
        task.setOnFailed(e  -> showInfo("Database error. Is XAMPP running?"));
        new Thread(task).start();
    }

    // ════════════════════════════════════════════════════════
    //  UI HELPERS
    // ════════════════════════════════════════════════════════
    private VBox buildStatCard(String icon, String bgColor, String label, Label valueLabel) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(18, 20, 18, 20));
        card.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 13; -fx-border-color: #dde5d8; -fx-border-radius: 13;" +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.07),10,0,0,2);"
        );
        StackPane iconBox = new StackPane();
        iconBox.setPrefSize(46,46); iconBox.setMinSize(46,46);
        iconBox.setStyle("-fx-background-color: "+bgColor+"; -fx-background-radius: 12;");
        Label ico = new Label(icon); ico.setStyle("-fx-font-size: 21;");
        iconBox.getChildren().add(ico);
        valueLabel.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: #1a2318;");
        Label lbl = new Label(label);
        lbl.setStyle("-fx-font-size: 12.5; -fx-text-fill: #607856;");
        card.getChildren().addAll(iconBox, valueLabel, lbl);
        return card;
    }

    private VBox guideCard(String title, String body) {
        VBox card = new VBox(8);
        card.setPadding(new Insets(16, 18, 16, 18));
        card.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 12; -fx-border-color: #dde5d8; -fx-border-radius: 12;" +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.06),8,0,0,2);"
        );
        Label t = new Label(title);
        t.setStyle("-fx-font-size: 13; -fx-font-weight: bold; -fx-text-fill: #1a2318;");
        Label b = new Label(body);
        b.setStyle("-fx-font-size: 12; -fx-text-fill: #607856;");
        b.setWrapText(true);
        card.getChildren().addAll(t, b);
        return card;
    }

    private Label sidebarStat(String label, String value) {
        Label l = new Label(label + ": " + value);
        l.setStyle("-fx-text-fill: rgba(255,255,255,0.72); -fx-font-size: 12.5;");
        return l;
    }

    private void updateSidebarLabel(Label l, String value) {
        if (l == null) return;
        String t = l.getText();
        int c = t.indexOf(':');
        if (c >= 0) l.setText(t.substring(0, c + 2) + value);
    }

    private void styleTable(TableView<?> table) {
        table.setStyle(
            "-fx-background-color: white;" +
            "-fx-background-radius: 12; -fx-border-color: #dde5d8; -fx-border-radius: 12;" +
            "-fx-effect: dropshadow(gaussian,rgba(0,0,0,0.07),10,0,0,2);"
        );
    }

    private TextField searchField(String prompt) {
        TextField tf = new TextField();
        tf.setPromptText(prompt);
        tf.setPrefWidth(270);
        tf.setStyle(
            "-fx-background-color: white; -fx-border-color: #dde5d8;" +
            "-fx-border-radius: 8; -fx-background-radius: 8;" +
            "-fx-padding: 8 12 8 12; -fx-font-size: 13;"
        );
        return tf;
    }

    private Button greenBtn(String text) {
        Button b = new Button(text);
        b.setStyle(
            "-fx-background-color: #1a6b3c; -fx-text-fill: white;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 16 8 16;"
        );
        return b;
    }

    private Button grayBtn(String text) {
        Button b = new Button(text);
        b.setStyle(
            "-fx-background-color: #e8ede8; -fx-text-fill: #607856;" +
            "-fx-font-size: 13; -fx-font-weight: bold;" +
            "-fx-background-radius: 8; -fx-cursor: hand; -fx-padding: 8 16 8 16;" +
            "-fx-border-color: #dde5d8; -fx-border-radius: 8;"
        );
        return b;
    }

    private Button makeDeleteBtn() {
        Button b = new Button("Delete");
        b.setStyle(
            "-fx-background-color: #fee2e2; -fx-text-fill: #c53030;" +
            "-fx-font-size: 11.5; -fx-font-weight: bold;" +
            "-fx-background-radius: 7; -fx-cursor: hand; -fx-padding: 5 11 5 11;"
        );
        return b;
    }

    private void confirmThenRun(String message, Runnable onConfirm) {
        Alert alert = new Alert(Alert.AlertType.CONFIRMATION);
        alert.setTitle("Confirm Delete");
        alert.setHeaderText(null);
        alert.setContentText(message);
        alert.getButtonTypes().setAll(ButtonType.YES, ButtonType.NO);
        alert.showAndWait().ifPresent(bt -> {
            if (bt == ButtonType.YES) onConfirm.run();
        });
    }

    private void showInfo(String message) {
        javafx.application.Platform.runLater(() -> {
            Alert a = new Alert(Alert.AlertType.INFORMATION, message, ButtonType.OK);
            a.setHeaderText(null);
            a.setTitle("GCReviewy Admin");
            a.showAndWait();
        });
    }
}