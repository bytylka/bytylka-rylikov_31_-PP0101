package org.example.kyrcah;

import javafx.fxml.FXML;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.stage.Stage;
import java.sql.*;

public class RegisterController {
    @FXML private TextField usernameField;
    @FXML private TextField emailField;
    @FXML private PasswordField passwordField;
    @FXML
    private void handleRegister() {
        String user = usernameField.getText().trim();
        String email = emailField.getText().trim();
        String pass = passwordField.getText();
        if (user.isEmpty() || email.isEmpty() || pass.isEmpty()) {
            showAlert("Ошибка", "Заполните все поля!");
            return;
        }
        if (user.length() < 3 || user.length() > 20) {
            showAlert("Ошибка", "Логин должен быть от 3 до 20 символов!");
            return;
        }
        if (!email.matches("^[A-Za-z0-9+_.-]+@(.+)$")) {
            showAlert("Ошибка", "Неверный формат Email!");
            return;
        }
        if (pass.length() < 6) {
            showAlert("Ошибка", "Пароль должен содержать минимум 6 символов!");
            return;
        }
        String hashed = PasswordHasher.hashPassword(pass);
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                     "INSERT INTO users (username, email, password_hash, is_active) VALUES (?, ?, ?, TRUE)")) {
            pstmt.setString(1, user);
            pstmt.setString(2, email);
            pstmt.setString(3, hashed);
            pstmt.executeUpdate();
            try (PreparedStatement select = conn.prepareStatement(
                    "SELECT user_id, username, email FROM users WHERE username = ?")) {
                select.setString(1, user);
                ResultSet rs = select.executeQuery();
                if (rs.next()) {
                    CurrentUser.login(rs.getInt("user_id"), rs.getString("username"), rs.getString("email"));
                }
            }
            closeRegisterWindow();
            showAlert("Успех", "Регистрация прошла успешно!");
        } catch (SQLException e) {
            if (e.getMessage().contains("users_username_key")) {
                showAlert("Ошибка", "Пользователь с таким логином уже существует.");
            } else if (e.getMessage().contains("users_email_key")) {
                showAlert("Ошибка", "Этот Email уже используется.");
            } else {
                showAlert("Ошибка", "Не удалось зарегистрировать: " + e.getMessage());
            }
        }
    }
    private void closeRegisterWindow() {
        Stage stage = (Stage) usernameField.getScene().getWindow();
        stage.close();
        if (HelloController.instance != null) HelloController.instance.updateUIForUser();
    }
    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}