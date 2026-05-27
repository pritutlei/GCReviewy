package gcreviewyadmin;

import javafx.concurrent.Task;
import javafx.geometry.*;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.layout.*;
import javafx.stage.Stage;

public class AdminLoginController {

    private final Stage   stage;
    private TextField     userField;
    private PasswordField passField;
    private Label         errLabel;
    private Button        loginBtn;

    public AdminLoginController(Stage stage) {
        this.stage = stage;
    }

    public Scene buildScene() {

        StackPane root = new StackPane();
        root.setStyle(
            "-fx-background-color: linear-gradient(to bottom right, #0a2914, #1a6b3c, #22883f);"
        );

        // Outer wrapper with drop shadow
        VBox cardWrap = new VBox(0);
        cardWrap.setMaxWidth(400);
        cardWrap.setStyle(
            "-fx-effect: dropshadow(gaussian, rgba(0,0,0,0.45), 55, 0, 0, 16);"
        );

        // Green-gold top stripe
        Region stripe = new Region();
        stripe.setPrefHeight(5);
        stripe.setStyle(
            "-fx-background-color: linear-gradient(to right, #1a6b3c, #e8a020);" +
            "-fx-background-radius: 20 20 0 0;"
        );

        // White card body
        VBox card = new VBox(16);
        card.setPadding(new Insets(38, 42, 38, 42));
        card.setStyle("-fx-background-color: white; -fx-background-radius: 0 0 20 20;");

        // Title section — clean, no emoji pill
        VBox logoBox = new VBox(6);
        logoBox.setAlignment(Pos.CENTER);
        logoBox.setPadding(new Insets(0, 0, 10, 0));

        Label title = new Label("GCReviewy");
        title.setStyle("-fx-font-size: 28; -fx-font-weight: bold; -fx-text-fill: #1a6b3c;");

        Label subtitle = new Label("Admin Panel");
        subtitle.setStyle("-fx-font-size: 14; -fx-font-weight: bold; -fx-text-fill: #607856;");

        Label restriction = new Label("Gordon College — Authorized Access Only");
        restriction.setStyle("-fx-font-size: 11.5; -fx-text-fill: #a0b0a0;");

        Separator sep = new Separator();
        sep.setPadding(new Insets(6, 0, 0, 0));

        logoBox.getChildren().addAll(title, subtitle, restriction, sep);

        // Username field
        VBox uGroup = new VBox(5);
        uGroup.getChildren().addAll(fieldLabel("USERNAME"), setupField(userField = new TextField(), "Enter username"));

        // Password field
        VBox pGroup = new VBox(5);
        passField = new PasswordField();
        passField.setPromptText("Enter password");
        styleInput(passField);
        passField.setOnAction(e -> doLogin());
        pGroup.getChildren().addAll(fieldLabel("PASSWORD"), passField);

        // Error label
        errLabel = new Label("");
        errLabel.setStyle("-fx-text-fill: #c53030; -fx-font-size: 12;");
        errLabel.setWrapText(true);
        errLabel.setMaxWidth(Double.MAX_VALUE);

        // Login button
        loginBtn = new Button("Log In");
        loginBtn.setMaxWidth(Double.MAX_VALUE);
        loginBtn.setPrefHeight(44);
        loginBtn.setStyle(
            "-fx-background-color: linear-gradient(to right, #1a6b3c, #22883f);" +
            "-fx-text-fill: white; -fx-font-size: 14; -fx-font-weight: bold;" +
            "-fx-background-radius: 10; -fx-cursor: hand;"
        );
        loginBtn.setOnAction(e -> doLogin());

        card.getChildren().addAll(logoBox, uGroup, pGroup, errLabel, loginBtn);
        cardWrap.getChildren().addAll(stripe, card);

        root.getChildren().add(cardWrap);
        StackPane.setAlignment(cardWrap, Pos.CENTER);

        return new Scene(root, 820, 580);
    }

    private TextField setupField(TextField f, String prompt) {
        f.setPromptText(prompt);
        styleInput(f);
        return f;
    }

    private void styleInput(TextInputControl f) {
        final String normal =
            "-fx-background-color: #f8fbf8; -fx-border-color: #dde5d8;" +
            "-fx-border-radius: 9; -fx-background-radius: 9;" +
            "-fx-padding: 11 13 11 13; -fx-font-size: 13.5;";
        final String focused =
            "-fx-background-color: white; -fx-border-color: #1a6b3c;" +
            "-fx-border-radius: 9; -fx-background-radius: 9;" +
            "-fx-padding: 11 13 11 13; -fx-font-size: 13.5;";
        f.setStyle(normal);
        f.focusedProperty().addListener((obs, old, on) -> f.setStyle(on ? focused : normal));
    }

    private Label fieldLabel(String text) {
        Label l = new Label(text);
        l.setStyle("-fx-font-size: 10.5; -fx-font-weight: bold; -fx-text-fill: #607856;");
        return l;
    }

    private void doLogin() {
        String user = userField.getText().trim();
        String pass = passField.getText();
        if (user.isEmpty()) { errLabel.setText("Username is required."); return; }
        if (pass.isEmpty()) { errLabel.setText("Password is required.");  return; }
        errLabel.setText("");

        loginBtn.setDisable(true);
        loginBtn.setText("Verifying…");

        Task<Boolean> task = new Task<>() {
            @Override protected Boolean call() { return AdminService.login(user, pass); }
        };
        task.setOnSucceeded(e -> {
            if (task.getValue()) {
                AdminDashboardController dash = new AdminDashboardController(stage);
                stage.setScene(dash.buildScene());
                stage.setTitle("GCReviewy — Admin Panel");
            } else {
                errLabel.setText("Incorrect username or password.");
            }
            loginBtn.setDisable(false);
            loginBtn.setText("Log In");
        });
        task.setOnFailed(e -> {
            errLabel.setText("Connection failed. Make sure XAMPP is running.");
            loginBtn.setDisable(false);
            loginBtn.setText("Log In");
        });
        new Thread(task).start();
    }
}