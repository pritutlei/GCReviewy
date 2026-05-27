package gcreviewyadmin;
 
import javafx.application.Application;
import javafx.stage.Stage;
 
public class Main extends Application {
 
    @Override
    public void start(Stage primaryStage) {
        primaryStage.setTitle("GCReviewy Admin — Login");
        primaryStage.setMinWidth(820);
        primaryStage.setMinHeight(580);
        primaryStage.setResizable(true);
 
        AdminLoginController login = new AdminLoginController(primaryStage);
        primaryStage.setScene(login.buildScene());
        primaryStage.show();
    }
 
    public static void main(String[] args) {
        launch(args);
    }
}
 