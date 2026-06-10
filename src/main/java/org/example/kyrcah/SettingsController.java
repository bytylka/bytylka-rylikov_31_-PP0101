package org.example.kyrcah;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.scene.Node;
import javafx.stage.Stage;
public class SettingsController {
    @FXML
    private void handleThemeToggle() {
        if (HelloController.instance != null) {
            HelloController.instance.toggleTheme();
        }
    }
    @FXML
    private void closeSettings(ActionEvent event) {
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        stage.close();
    }
}