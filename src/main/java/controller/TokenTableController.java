package main.java.controller;

import com.struk.Kartu;
import com.struk.TokenBonus;
import com.struk.TokenReguler;
import java.sql.SQLException;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.Label;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import main.java.database.KartuDAO;

public class TokenTableController {

    @FXML private TextField namaField;
    @FXML private ToggleGroup tipeGroup;
    @FXML private RadioButton regulerRadio;
    @FXML private RadioButton bonusRadio;
    @FXML private TextField hargaField;
    @FXML private TextField qtyField;

    @FXML private GridPane regulerBox;
    @FXML private TextField jumlahTokenField;

    @FXML private GridPane bonusBox;
    @FXML private TextField promoField;
    @FXML private TextField bonusTokenField;

    @FXML private TableView<Kartu> tokenTable;
    @FXML private Label lblStatus;

    private final ObservableList<Kartu> data = FXCollections.observableArrayList();
    private final KartuDAO kartuDAO = new KartuDAO();

    @FXML
    public void initialize() {
        refreshTable();

        tipeGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (regulerRadio.isSelected()) {
                regulerBox.setVisible(true);
                regulerBox.setManaged(true);
                bonusBox.setVisible(false);
                bonusBox.setManaged(false);
            } else {
                regulerBox.setVisible(false);
                regulerBox.setManaged(false);
                bonusBox.setVisible(true);
                bonusBox.setManaged(true);
            }
        });

        tokenTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                namaField.setText(newVal.getNamaItem());
                hargaField.setText(String.valueOf(newVal.getHarga()));
                qtyField.setText(String.valueOf(newVal.getQty()));

                if (newVal instanceof TokenReguler tr) {
                    regulerRadio.setSelected(true);
                    jumlahTokenField.setText(String.valueOf(tr.getJumlahToken()));
                    promoField.clear();
                    bonusTokenField.clear();
                } else if (newVal instanceof TokenBonus tb) {
                    bonusRadio.setSelected(true);
                    promoField.setText(tb.getJenisPromo());
                    bonusTokenField.setText(String.valueOf(tb.getBonusToken()));
                    jumlahTokenField.clear();
                }
            }
        });
    }

    private void refreshTable() {
        try {
            data.setAll(kartuDAO.getAllKartu());
            tokenTable.setItems(data);
            lblStatus.setText("Status: Connected to PostgreSQL successfully! (Total: " + data.size() + " produk)");
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleSubmit() {
        Kartu item = createItemFromForm(-1);
        if (item == null) return;

        try {
            int newId = kartuDAO.insertKartu(item);
            if (newId != -1) {
                refreshTable();
                handleClear();
                lblStatus.setText("Produk " + item.getNamaItem() + " berhasil disimpan ke PostgreSQL.");
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal menyimpan: " + e.getMessage());
        }
    }

    @FXML
    private void handleUpdate() {
        Kartu selected = tokenTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih produk yang ingin diupdate.");
            return;
        }

        Kartu item = createItemFromForm(selected.getId());
        if (item == null) return;

        try {
            if (kartuDAO.updateKartu(item)) {
                refreshTable();
                handleClear();
                lblStatus.setText("Produk " + item.getNamaItem() + " berhasil diupdate di PostgreSQL.");
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal mengupdate: " + e.getMessage());
        }
    }

    @FXML
    private void handleDelete() {
        Kartu selected = tokenTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih produk yang ingin dihapus.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Yakin ingin menghapus " + selected.getNamaItem() + "?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            try {
                if (kartuDAO.deleteKartu(selected.getId())) {
                    refreshTable();
                    handleClear();
                    lblStatus.setText("Produk berhasil dihapus dari PostgreSQL.");
                }
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal menghapus: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleClear() {
        namaField.clear();
        hargaField.clear();
        qtyField.setText("1");
        jumlahTokenField.clear();
        promoField.clear();
        bonusTokenField.clear();
        regulerRadio.setSelected(true);
        tokenTable.getSelectionModel().clearSelection();
    }

    private Kartu createItemFromForm(int id) {
        String nama = namaField.getText() != null ? namaField.getText().trim() : "";
        String strHarga = hargaField.getText() != null ? hargaField.getText().trim() : "";
        String strQty = qtyField.getText() != null ? qtyField.getText().trim() : "1";

        if (nama.isEmpty() || strHarga.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Validasi", "Nama Item dan Harga wajib diisi.");
            return null;
        }

        int harga;
        int qty;
        try {
            harga = Integer.parseInt(strHarga);
            qty = Integer.parseInt(strQty);
        } catch (NumberFormatException e) {
            showAlert(Alert.AlertType.WARNING, "Validasi", "Harga dan Qty harus berupa angka bulat.");
            return null;
        }

        if (regulerRadio.isSelected()) {
            String strJml = jumlahTokenField.getText() != null ? jumlahTokenField.getText().trim() : "0";
            int jmlToken = 0;
            try {
                if (!strJml.isEmpty()) jmlToken = Integer.parseInt(strJml);
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.WARNING, "Validasi", "Jumlah Token harus berupa angka.");
                return null;
            }
            return new TokenReguler(id, nama, harga, qty, jmlToken);
        } else {
            String promo = promoField.getText() != null ? promoField.getText().trim() : "";
            String strBonus = bonusTokenField.getText() != null ? bonusTokenField.getText().trim() : "0";
            int bonus = 0;
            try {
                if (!strBonus.isEmpty()) bonus = Integer.parseInt(strBonus);
            } catch (NumberFormatException e) {
                showAlert(Alert.AlertType.WARNING, "Validasi", "Bonus Token harus berupa angka.");
                return null;
            }
            return new TokenBonus(id, nama, harga, qty, promo, bonus);
        }
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type, msg, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
