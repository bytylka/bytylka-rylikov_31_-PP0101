        package org.example.kyrcah;

        import javafx.application.Application;
        import javafx.fxml.FXMLLoader;
        import javafx.scene.Scene;
        import javafx.stage.Stage;

        import java.io.IOException;
        public class HelloApplication extends Application {
            @Override
            public void start(Stage stage) throws IOException {
                FXMLLoader fxmlLoader = new FXMLLoader(getClass().getResource("welcome-view.fxml"));
                Scene scene = new Scene(fxmlLoader.load(), 600, 450);

                String css = getClass().getResource("style.css").toExternalForm();
                scene.getStylesheets().add(css);

                stage.setTitle("КиноМир — Добро пожаловать");
                stage.setScene(scene);
                stage.show();
            }
            public static void main(String[] args) {
                launch(args);
            }
        }