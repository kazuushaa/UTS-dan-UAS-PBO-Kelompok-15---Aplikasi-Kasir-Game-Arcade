package main.java.controller;

import java.io.IOException;
import javafx.application.Platform;
import javafx.fxml.FXML;
import javafx.fxml.FXMLLoader;
import javafx.scene.Scene;
import javafx.scene.layout.BorderPane;
import javafx.scene.layout.VBox;
import javafx.stage.Stage;

public class MainWindowController {

    @FXML private BorderPane rootPane;

    @FXML
    private void handleOpenOperator() {
        openTableStage("Manage Operator", "/main/resources/operator_table.fxml", 680, 520);
    }

    @FXML
    private void handleOpenToken() {
        openTableStage("Manage Token / Produk", "/main/resources/token_table.fxml", 820, 580);
    }

    @FXML
    private void handleOpenTransaksi() {
        openTableStage("Manage Transaksi Kasir", "/main/resources/transaksi_table.fxml", 860, 700);
    }

    @FXML
    private void handleExit() {
        Platform.exit();
    }

    private void openTableStage(String title, String fxmlFile, double width, double height) {
        try {
            FXMLLoader loader = new FXMLLoader(getClass().getResource(fxmlFile));
            VBox root = loader.load();
            Stage stage = new Stage();
            stage.setTitle(title);
            Scene scene = new Scene(root, width, height);
            scene.getStylesheets().add(getClass().getResource("/main/resources/css/style.css").toExternalForm());
            stage.setScene(scene);
            stage.show();
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
