package org.example.kyrcah;

import javafx.event.ActionEvent;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Node;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.stage.FileChooser;
import javafx.stage.Stage;

import java.io.File;
import java.sql.*;

public class ProfileController {

    @FXML private TextField fullNameField;
    @FXML private DatePicker birthDatePicker;
    @FXML private TextArea statusArea;
    @FXML private TextField genreField;
    @FXML private TextField avatarUrlField;
    @FXML private ImageView avatarImageView;
    @FXML private Label reviewsCountLabel;
    private String currentAvatarUrl = "";
    @FXML
    public void initialize() {
        if (CurrentUser.isLoggedIn()) {
            loadProfile();
        } else {
            showAlert("Ошибка", "Вы не авторизованы!");
        }
    }
    @FXML
    private void handleChooseAvatar(ActionEvent event) {
        FileChooser fileChooser = new FileChooser();
        fileChooser.setTitle("Выберите аватар");
        fileChooser.getExtensionFilters().addAll(
                new FileChooser.ExtensionFilter("Изображения", "*.png", "*.jpg", "*.jpeg")
        );
        Stage stage = (Stage) ((Node) event.getSource()).getScene().getWindow();
        File selectedFile = fileChooser.showOpenDialog(stage);

        if (selectedFile != null) {
            currentAvatarUrl = selectedFile.toURI().toString();
            avatarImageView.setImage(new Image(currentAvatarUrl, true));
            if (avatarUrlField != null) {
                avatarUrlField.setText(currentAvatarUrl);
            }
        }
    }
    private void loadProfile() {
        try (Connection conn = DatabaseConfig.getConnection()) {
            PreparedStatement check = conn.prepareStatement(
                    "INSERT INTO profiles (user_id, full_name, avatar_url) " +
                            "VALUES (?, ?, ?) ON CONFLICT (user_id) DO NOTHING");
            check.setInt(1, CurrentUser.getId());
            check.setString(2, CurrentUser.getUsername());
            check.setString(3, "https://i.pravatar.cc/300?img=" + (CurrentUser.getId() % 70 + 1));
            check.executeUpdate();
            PreparedStatement select = conn.prepareStatement(
                    "SELECT full_name, birth_date, status, favorite_genre, avatar_url, " +
                            "(SELECT COUNT(*) FROM reviews WHERE user_id = ?) as review_count " +
                            "FROM profiles WHERE user_id = ?");
            select.setInt(1, CurrentUser.getId());
            select.setInt(2, CurrentUser.getId());
            ResultSet rs = select.executeQuery();
            if (rs.next()) {
                fullNameField.setText(rs.getString("full_name") != null ? rs.getString("full_name") : "");
                if (rs.getDate("birth_date") != null) {
                    birthDatePicker.setValue(rs.getDate("birth_date").toLocalDate());
                }
                statusArea.setText(rs.getString("status") != null ? rs.getString("status") : "");
                genreField.setText(rs.getString("favorite_genre") != null ? rs.getString("favorite_genre") : "");
                String url = rs.getString("avatar_url");
                if (avatarUrlField != null) {
                    avatarUrlField.setText(url != null ? url : "");
                }
                currentAvatarUrl = url != null ? url : "";
                if (url != null && !url.isEmpty()) {
                    avatarImageView.setImage(new Image(url, true));
                }
                if (reviewsCountLabel != null) {
                    reviewsCountLabel.setText("Отзывов оставлено: " + rs.getInt("review_count"));
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Ошибка загрузки", e.getMessage());
        }
    }
    @FXML
    private void handleSaveProfile() {
        if (fullNameField.getText().trim().length() > 100) {
            showAlert("Ошибка", "Имя слишком длинное!");
            return;
        }
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                     "INSERT INTO profiles (user_id, full_name, birth_date, status, favorite_genre, avatar_url) " +
                             "VALUES (?, ?, ?, ?, ?, ?) " +
                             "ON CONFLICT (user_id) DO UPDATE SET " +
                             "full_name = EXCLUDED.full_name, " +
                             "birth_date = EXCLUDED.birth_date, " +
                             "status = EXCLUDED.status, " +
                             "favorite_genre = EXCLUDED.favorite_genre, " +
                             "avatar_url = EXCLUDED.avatar_url")) {
            pstmt.setInt(1, CurrentUser.getId());
            pstmt.setString(2, fullNameField.getText().trim());
            pstmt.setDate(3, birthDatePicker.getValue() != null ? java.sql.Date.valueOf(birthDatePicker.getValue()) : null);
            pstmt.setString(4, statusArea.getText() != null ? statusArea.getText().trim() : "");
            pstmt.setString(5, genreField.getText() != null ? genreField.getText().trim() : "");
            String urlToSave = (avatarUrlField != null && avatarUrlField.getText() != null)
                    ? avatarUrlField.getText().trim()
                    : currentAvatarUrl;
            pstmt.setString(6, urlToSave);
            pstmt.executeUpdate();
            if (!urlToSave.isEmpty()) {
                avatarImageView.setImage(new Image(urlToSave, true));
            }
            showAlert("Успех", "Профиль сохранён!");
        } catch (Exception e) {
            showAlert("Ошибка сохранения", e.getMessage());
        }
    }
    @FXML
    private void handleBack() {
        Stage stage = (Stage) fullNameField.getScene().getWindow();
        stage.close();
    }
    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.setContentText(content);
        alert.showAndWait();
    }
}