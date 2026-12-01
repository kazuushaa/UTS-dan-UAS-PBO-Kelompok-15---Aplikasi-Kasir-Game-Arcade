package main.java.controller;

import com.struk.Operator;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import main.java.database.OperatorDAO;

public class OperatorTableController {

    @FXML private TextField nameField;
    @FXML private TextField terminalField;
    @FXML private TableView<Operator> operatorTable;
    @FXML private Label lblStatus;

    private final ObservableList<Operator> data = FXCollections.observableArrayList();
    private final OperatorDAO operatorDAO = new OperatorDAO();

    @FXML
    public void initialize() {
        refreshTable();

        operatorTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                nameField.setText(newVal.getNamaOperator());
                terminalField.setText(newVal.getTerminal());
            }
        });
    }

    private void refreshTable() {
        try {
            data.setAll(operatorDAO.getAllOperators());
            operatorTable.setItems(data);
            lblStatus.setText("Status: Connected to PostgreSQL successfully! (Total: " + data.size() + ")");
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSubmit() {
        String name = nameField.getText() != null ? nameField.getText().trim() : "";
        String terminal = terminalField.getText() != null ? terminalField.getText().trim() : "";

        if (name.isEmpty() || terminal.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validasi", "Nama dan Terminal tidak boleh kosong.");
            return;
        }

        Operator op = new Operator(name, terminal);
        try {
            int newId = operatorDAO.insertOperator(op);
            if (newId != -1) {
                refreshTable();
                handleClear();
                lblStatus.setText("Operator " + name + " berhasil disimpan ke PostgreSQL.");
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal menyimpan: " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        Operator selected = operatorTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih operator yang ingin diupdate.");
            return;
        }

        String name = nameField.getText() != null ? nameField.getText().trim() : "";
        String terminal = terminalField.getText() != null ? terminalField.getText().trim() : "";

        if (name.isEmpty() || terminal.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validasi", "Nama dan Terminal tidak boleh kosong.");
            return;
        }

        selected.setNamaOperator(name);
        selected.setTerminal(terminal);
        try {
            if (operatorDAO.updateOperator(selected)) {
                refreshTable();
                handleClear();
                lblStatus.setText("Operator " + name + " berhasil diupdate di PostgreSQL.");
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal mengupdate: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Operator selected = operatorTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih operator yang ingin dihapus.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Yakin ingin menghapus operator " + selected.getNamaOperator() + "?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            try {
                if (operatorDAO.deleteOperator(selected.getId())) {
                    refreshTable();
                    handleClear();
                    lblStatus.setText("Operator berhasil dihapus dari PostgreSQL.");
                }
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal menghapus: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleClear() {
        nameField.clear();
        terminalField.clear();
        operatorTable.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type, msg, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
