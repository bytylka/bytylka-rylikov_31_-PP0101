package org.example.kyrcah;

import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.Button;
import javafx.stage.Stage;

public class WelcomeController {
    @FXML private Button btnGuest;
    @FXML
    private void handleLogin() {
        openWindow("login-view.fxml", "Вход");
    }
    @FXML
    private void handleRegister() {
        openWindow("register-view.fxml", "Регистрация");
    }
    @FXML
    private void handleGuest() {
        openWindow("hello-view.fxml", "КиноМир — Главная");
        if (btnGuest != null && btnGuest.getScene() != null) {
            Stage stage = (Stage) btnGuest.getScene().getWindow();
            stage.close();
        }
    }
    private void openWindow(String fxml, String title) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxml));
            Scene scene = new Scene(loader.load());
            var css = getClass().getResource("/org/example/kyrcah/style.css");
            if (css != null) scene.getStylesheets().add(css.toExternalForm());
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle(title);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
}