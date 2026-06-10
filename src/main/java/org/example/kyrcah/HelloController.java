package org.example.kyrcah;

import javafx.application.Platform;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.collections.transformation.FilteredList;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.control.*;
import javafx.scene.image.Image;
import javafx.scene.image.ImageView;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

import java.awt.Desktop;
import java.net.URI;
import java.sql.*;

public class HelloController {

    public static HelloController instance;
    private Scene mainScene;
    private boolean isDarkTheme = true;

    @FXML private ListView<Movie> movieListView;
    @FXML private VBox detailsPane;
    @FXML private Label titleLabel, descriptionLabel, ratingLabel, userLabel;
    @FXML private TextArea reviewsArea, myReviewArea;
    @FXML private Slider ratingSlider;
    @FXML private TabPane tabPane;
    @FXML private TextField searchField;
    @FXML private Button btnLogin, btnRegister, btnLogout;
    @FXML private ImageView posterImageView;
    private ObservableList<Movie> allMovies = FXCollections.observableArrayList();
    @FXML
    public void initialize() {
        instance = this;
        movieListView.setCellFactory(param -> new ListCell<Movie>() {
            @Override
            protected void updateItem(Movie item, boolean empty) {
                super.updateItem(item, empty);
                setText(empty || item == null ? null : item.getTitle());
            }
        });
        movieListView.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) showMovieDetails(newVal);
        });
        tabPane.getSelectionModel().selectedItemProperty().addListener((obs, oldTab, newTab) -> {
            if (newTab == null) return;
            Movie selected = movieListView.getSelectionModel().getSelectedItem();
            if (selected == null) return;

            if ("Отзывы".equals(newTab.getText())) loadReviews(selected.getId());
            else if ("Оценить".equals(newTab.getText())) loadMyReview(selected.getId());
        });
        updateUIForUser();
        loadMovies();

        FilteredList<Movie> filtered = new FilteredList<>(allMovies, p -> true);
        movieListView.setItems(filtered);
        searchField.textProperty().addListener((obs, old, newVal) ->
                filtered.setPredicate(m -> newVal == null || newVal.isEmpty() ||
                        m.getTitle().toLowerCase().contains(newVal.toLowerCase())));

        Platform.runLater(() -> mainScene = movieListView.getScene());
    }
    public void updateUIForUser() {
        Platform.runLater(() -> {
            if (userLabel == null) return;
            if (CurrentUser.isLoggedIn()) {
                userLabel.setText(CurrentUser.getUsername());
                if (btnLogin != null) btnLogin.setVisible(false);
                if (btnRegister != null) btnRegister.setVisible(false);
                if (btnLogout != null) btnLogout.setVisible(true);
            } else {
                userLabel.setText("Гость");
                if (btnLogin != null) btnLogin.setVisible(true);
                if (btnRegister != null) btnRegister.setVisible(true);
                if (btnLogout != null) btnLogout.setVisible(false);
            }
        });
    }
    private void loadMovies() {
        allMovies.clear();
        try (Connection conn = DatabaseConfig.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM movies ORDER BY title")) {
            while (rs.next()) {
                allMovies.add(new Movie(
                        rs.getInt("movie_id"),
                        rs.getString("title"),
                        rs.getString("description"),
                        rs.getDouble("average_rating"),
                        rs.getString("poster_url")
                ));
            }
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }
    private void showMovieDetails(Movie movie) {
        detailsPane.setVisible(true);
        titleLabel.setText(movie.getTitle());
        descriptionLabel.setText(movie.getDescription());
        ratingLabel.setText(String.format("Рейтинг: %.2f / 10", movie.getRating()));
        posterImageView.setImage(new Image(movie.getPosterUrl(), true));
    }
    @FXML
    private void openProfileWindow() {
        if (!CurrentUser.isLoggedIn()) {
            showAlert("Ошибка", "Войдите в аккаунт, чтобы открыть профиль!");
            return;
        }
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/kyrcah/profile-view.fxml"));
            if (loader.getLocation() == null) {
                loader = new FXMLLoader(getClass().getClassLoader().getResource("org/example/kyrcah/profile-view.fxml"));
            }
            Scene scene = new Scene(loader.load(), 460, 580);
            var css = getClass().getResource("/org/example/kyrcah/style.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            }
            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Профиль — " + CurrentUser.getUsername());
            stage.setResizable(false);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Ошибка загрузки профиля",
                    "Не удалось открыть profile-view.fxml\n\n" +
                            "Убедитесь, что файл находится в:\n" +
                            "src/main/resources/org/example/kyrcah/profile-view.fxml\n\nОшибка: " + e.getMessage());
        }
    }
    @FXML
    private void handleThemeChange() {
        isDarkTheme = !isDarkTheme;
        if (mainScene != null && mainScene.getRoot() != null) {
            if (isDarkTheme) {
                mainScene.getRoot().getStyleClass().remove("light-theme");
            } else {
                mainScene.getRoot().getStyleClass().add("light-theme");
            }
        }
        showAlert("Настройки", "Тема успешно сменена на: " + (isDarkTheme ? "Тёмную" : "Светлую"));
    }
    @FXML
    private void handleSubmitReview() {
        Movie selected = movieListView.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert("Ошибка", "Выберите фильм!");
            return;
        }
        if (!CurrentUser.isLoggedIn()) {
            showAlert("Ошибка", "Войдите в аккаунт!");
            return;
        }
        if (myReviewArea.getText().trim().isEmpty()) {
            showAlert("Ошибка", "Напишите отзыв!");
            return;
        }
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement("CALL add_or_update_review(?, ?, ?, ?)")) {
            pstmt.setInt(1, CurrentUser.getId());
            pstmt.setInt(2, selected.getId());
            pstmt.setInt(3, (int) ratingSlider.getValue());
            pstmt.setString(4, myReviewArea.getText().trim());
            pstmt.execute();
            loadMovies();
            loadReviews(selected.getId());
            loadMyReview(selected.getId());
            myReviewArea.clear();
            ratingSlider.setValue(5);
            showAlert("Успех", "Отзыв успешно сохранён/обновлён!");
        } catch (SQLException e) {
            showAlert("Ошибка", "Не удалось сохранить отзыв: " + e.getMessage());
        }
    }
    private void loadReviews(int movieId) {
        reviewsArea.clear();
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                     "SELECT u.username, r.rating, r.review_text FROM reviews r " +
                             "JOIN users u ON r.user_id = u.user_id WHERE r.movie_id = ? ORDER BY r.created_at DESC")) {
            pstmt.setInt(1, movieId);
            ResultSet rs = pstmt.executeQuery();
            StringBuilder sb = new StringBuilder();
            while (rs.next()) {
                sb.append(String.format("[%d/10] %s — %s\n\n",
                        rs.getInt("rating"), rs.getString("username"), rs.getString("review_text")));
            }
            reviewsArea.setText(sb.length() > 0 ? sb.toString() : "Пока нет отзывов.");
        } catch (SQLException e) { e.printStackTrace(); }
    }
    private void loadMyReview(int movieId) {
        if (!CurrentUser.isLoggedIn()) return;
        myReviewArea.clear();
        ratingSlider.setValue(5);
        try (Connection conn = DatabaseConfig.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(
                     "SELECT rating, review_text FROM reviews WHERE movie_id = ? AND user_id = ?")) {
            pstmt.setInt(1, movieId);
            pstmt.setInt(2, CurrentUser.getId());
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                ratingSlider.setValue(rs.getInt("rating"));
                myReviewArea.setText(rs.getString("review_text"));
            }
        } catch (SQLException e) { e.printStackTrace(); }
    }
    private void showAlert(String title, String content) {
        Alert alert = new Alert(Alert.AlertType.INFORMATION);
        alert.setTitle(title);
        alert.setContentText(content);
        alert.showAndWait();
    }
    @FXML private void openLogin() { openWindow("login-view.fxml", "Вход"); }
    @FXML private void openRegister() { openWindow("register-view.fxml", "Регистрация"); }

    @FXML
    private void handleLogout() {
        CurrentUser.logout();
        updateUIForUser();
        detailsPane.setVisible(false);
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
    @FXML
    private void handleOpenLink() {
        try {
            String title = titleLabel.getText().replace(" ", "+");
            Desktop.getDesktop().browse(new URI("https://www.google.com/search?q=смотреть+" + title));
        } catch (Exception e) {
            e.printStackTrace();
        }
    }
    @FXML
    private void openSettings() {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource("/org/example/kyrcah/settings-view.fxml"));
            Scene scene = new Scene(loader.load(), 350, 200);

            var css = getClass().getResource("/org/example/kyrcah/style.css");
            if (css != null) {
                scene.getStylesheets().add(css.toExternalForm());
            }
            if (!isDarkTheme) {
                scene.getRoot().getStyleClass().add("light-theme");
            }

            Stage stage = new Stage();
            stage.setScene(scene);
            stage.setTitle("Настройки");
            stage.setResizable(false);
            stage.show();
        } catch (Exception e) {
            e.printStackTrace();
            showAlert("Ошибка", "Не удалось открыть настройки.");
        }
    }
    public void toggleTheme() {
        isDarkTheme = !isDarkTheme;
        if (mainScene != null && mainScene.getRoot() != null) {
            if (isDarkTheme) {
                mainScene.getRoot().getStyleClass().remove("light-theme");
            } else {
                mainScene.getRoot().getStyleClass().add("light-theme");
            }
        }
    }
}