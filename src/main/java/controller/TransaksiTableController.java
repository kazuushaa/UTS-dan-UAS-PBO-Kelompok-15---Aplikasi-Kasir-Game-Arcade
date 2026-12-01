package main.java.controller;

import com.struk.CetakStruk;
import com.struk.Kartu;
import com.struk.Operator;
import com.struk.TokenBonus;
import com.struk.TokenReguler;
import com.struk.Transaksi;
import com.struk.TransaksiQR;
import com.struk.TransaksiTunai;
import java.awt.Desktop;
import java.io.File;
import java.io.FileWriter;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintWriter;
import java.nio.charset.StandardCharsets;
import java.sql.SQLException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;
import javafx.fxml.FXML;
import javafx.scene.control.Alert;
import javafx.scene.control.ButtonType;
import javafx.scene.control.ComboBox;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.RadioButton;
import javafx.scene.control.TableView;
import javafx.scene.control.TextField;
import javafx.scene.control.ToggleGroup;
import javafx.scene.layout.GridPane;
import main.java.database.KartuDAO;
import main.java.database.OperatorDAO;
import main.java.database.TransaksiDAO;

public class TransaksiTableController implements CetakStruk {

    @FXML private TextField noStrukField;
    @FXML private ComboBox<Operator> operatorComboBox;
    @FXML private ComboBox<Kartu> produkComboBox;
    @FXML private ListView<String> cartListView;

    @FXML private ToggleGroup metodeGroup;
    @FXML private RadioButton tunaiRadio;
    @FXML private RadioButton qrRadio;

    @FXML private GridPane tunaiBox;
    @FXML private TextField bayarField;
    @FXML private Label lblKembalian;

    @FXML private GridPane qrBox;
    @FXML private ComboBox<String> providerComboBox;
    @FXML private TextField remarksField;

    @FXML private Label lblTotal;
    @FXML private Label lblStatus;
    @FXML private TableView<Transaksi> transaksiTable;

    private final ObservableList<Transaksi> data = FXCollections.observableArrayList();
    private final ObservableList<Kartu> cartItems = FXCollections.observableArrayList();
    private final ObservableList<String> cartDisplayList = FXCollections.observableArrayList();

    private final TransaksiDAO transaksiDAO = new TransaksiDAO();
    private final OperatorDAO operatorDAO = new OperatorDAO();
    private final KartuDAO kartuDAO = new KartuDAO();

    private static final double CART_ROW_HEIGHT = 26.0;
    private static final int CART_MAX_VISIBLE_ROWS = 6;

    private int currentTotal = 0;

    @FXML
    public void initialize() {
        cartListView.setItems(cartDisplayList);
        cartListView.setFixedCellSize(CART_ROW_HEIGHT);
        Label emptyPlaceholder = new Label("Keranjang masih kosong (pilih barang lalu klik Add)");
        emptyPlaceholder.setStyle("-fx-text-fill: #95a5a6; -fx-font-style: italic;");
        cartListView.setPlaceholder(emptyPlaceholder);
        updateCartHeight();

        transaksiTable.setItems(data);

        loadReferenceData();
        refreshTransaksiTable();
        generateNewNoStruk();

        metodeGroup.selectedToggleProperty().addListener((obs, oldVal, newVal) -> {
            if (tunaiRadio.isSelected()) {
                tunaiBox.setVisible(true);
                tunaiBox.setManaged(true);
                qrBox.setVisible(false);
                qrBox.setManaged(false);
            } else {
                tunaiBox.setVisible(false);
                tunaiBox.setManaged(false);
                qrBox.setVisible(true);
                qrBox.setManaged(true);
            }
        });

        bayarField.textProperty().addListener((obs, oldVal, newVal) -> {
            updateKembalian();
        });

        transaksiTable.getSelectionModel().selectedItemProperty().addListener((obs, oldVal, newVal) -> {
            if (newVal != null) {
                lblStatus.setText("Dipilih: Transaksi #" + newVal.getNoStruk() + " (" + newVal.getMetode() + ") - Total: Rp " + newVal.getTotal());
            }
        });
    }

    private void loadReferenceData() {
        try {
            operatorComboBox.setItems(FXCollections.observableArrayList(operatorDAO.getAllOperators()));
            produkComboBox.setItems(FXCollections.observableArrayList(kartuDAO.getAllKartu()));

            if (!operatorComboBox.getItems().isEmpty()) {
                operatorComboBox.getSelectionModel().selectFirst();
            }
            if (!produkComboBox.getItems().isEmpty()) {
                produkComboBox.getSelectionModel().selectFirst();
            }
        } catch (SQLException e) {
            lblStatus.setText("Gagal memuat data master: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void refreshTransaksiTable() {
        try {
            data.setAll(transaksiDAO.getAllTransaksi());
            transaksiTable.setItems(data);
            lblStatus.setText("Status: Connected to PostgreSQL successfully! (Total Transaksi: " + data.size() + ")");
        } catch (SQLException e) {
            lblStatus.setText("Status: Connection failed! " + e.getMessage());
            e.printStackTrace();
        }
    }

    private void generateNewNoStruk() {
        noStrukField.setText(transaksiDAO.getNextNoStruk());
    }

    @FXML
    private void handleAddProduk() {
        Kartu selected = produkComboBox.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih produk dari katalog.");
            return;
        }

        int qty = selected.getQty() > 0 ? selected.getQty() : 1;

        Kartu cartItem;
        if (selected instanceof TokenReguler tr) {
            cartItem = new TokenReguler(tr.getId(), tr.getNamaItem(), tr.getHarga(), qty, tr.getJumlahToken());
        } else if (selected instanceof TokenBonus tb) {
            cartItem = new TokenBonus(tb.getId(), tb.getNamaItem(), tb.getHarga(), qty, tb.getJenisPromo(), tb.getBonusToken());
        } else {
            cartItem = new TokenReguler(selected.getId(), selected.getNamaItem(), selected.getHarga(), qty, 0);
        }

        cartItems.add(cartItem);
        recalculateCart();
        lblStatus.setText("Berhasil menambah " + selected.getNamaItem());
    }

    @FXML
    private void handleRemoveProduk() {
        int selectedIndex = cartListView.getSelectionModel().getSelectedIndex();
        if (selectedIndex >= 0 && selectedIndex < cartItems.size()) {
            cartItems.remove(selectedIndex);
            recalculateCart();
            lblStatus.setText("Item berhasil dihapus dari keranjang.");
        } else {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih item di keranjang yang ingin dihapus.");
        }
    }

    private void updateCartHeight() {
        int count = cartDisplayList.size();
        double targetHeight;
        if (count <= 1) {
            targetHeight = 50.0;
        } else {
            int visibleRows = Math.min(CART_MAX_VISIBLE_ROWS, count);
            targetHeight = visibleRows * CART_ROW_HEIGHT + 12.0;
        }
        cartListView.setMinHeight(targetHeight);
        cartListView.setPrefHeight(targetHeight);
        cartListView.setMaxHeight(targetHeight);
    }

    private void recalculateCart() {
        cartDisplayList.clear();
        currentTotal = 0;

        for (int i = 0; i < cartItems.size(); i++) {
            Kartu item = cartItems.get(i);
            currentTotal += item.getSubtotal();
            String display = String.format("%d. %s  (x%d)  -  Rp %,d  [%s]",
                    (i + 1), item.getNamaItem(), item.getQty(), item.getSubtotal(), item.getDetailItem());
            cartDisplayList.add(display);
        }

        updateCartHeight();
        lblTotal.setText(String.format("TOTAL: Rp %,d", currentTotal));
        updateKembalian();
    }

    private void updateKembalian() {
        if (!tunaiRadio.isSelected()) {
            lblKembalian.setText("");
            return;
        }
        try {
            String text = bayarField.getText() != null ? bayarField.getText().trim() : "0";
            if (text.isEmpty()) text = "0";
            int bayar = Integer.parseInt(text);
            int kembalian = bayar - currentTotal;
            if (kembalian >= 0) {
                lblKembalian.setText(String.format("Kembalian: Rp %,d", kembalian));
                lblKembalian.setStyle("-fx-font-weight: bold; -fx-text-fill: #27ae60;");
            } else {
                lblKembalian.setText(String.format("Kurang: Rp %,d", Math.abs(kembalian)));
                lblKembalian.setStyle("-fx-font-weight: bold; -fx-text-fill: #e74c3c;");
            }
        } catch (NumberFormatException e) {
            lblKembalian.setText("Nominal tidak valid");
            lblKembalian.setStyle("-fx-font-weight: bold; -fx-text-fill: #e74c3c;");
        }
    }

    @FXML
    private void handleSubmit() {
        if (cartItems.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Keranjang belanja masih kosong.");
            return;
        }

        Operator operator = operatorComboBox.getSelectionModel().getSelectedItem();
        if (operator == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih operator kasir terlebih dahulu.");
            return;
        }

        String noStruk = noStrukField.getText() != null ? noStrukField.getText().trim() : "";
        if (noStruk.isEmpty()) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Nomor struk tidak boleh kosong.");
            return;
        }

        Transaksi trx;
        if (tunaiRadio.isSelected()) {
            int bayar;
            try {
                bayar = Integer.parseInt(bayarField.getText().trim());
            } catch (Exception e) {
                showAlert(Alert.AlertType.WARNING, "Validasi", "Nominal bayar harus berupa angka.");
                return;
            }

            if (bayar < currentTotal) {
                showAlert(Alert.AlertType.WARNING, "Validasi", "Nominal bayar kurang dari total belanja.");
                return;
            }

            TransaksiTunai tunai = new TransaksiTunai(noStruk, bayar);
            tunai.setKembalian(bayar - currentTotal);
            trx = tunai;
        } else {
            String provider = providerComboBox.getValue() != null ? providerComboBox.getValue() : "QRIS";
            String remarks = remarksField.getText() != null ? remarksField.getText().trim() : "Sukses";
            trx = new TransaksiQR(noStruk, provider, remarks);
        }

        trx.setObjOperator(operator);
        for (Kartu item : cartItems) {
            trx.tambahBarang(item);
        }
        trx.setTotal(currentTotal);
        trx.setTanggalWaktu(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd-MM-yyyy HH:mm:ss")));

        try {
            int generatedId = transaksiDAO.insertTransaksi(trx);
            if (generatedId != -1) {
                // Juga simpan ke file teks log_transaksi.txt (sesuai method simpanKeFile di class diagram)
                trx.simpanKeFile();

                refreshTransaksiTable();
                lblStatus.setText("Transaksi #" + noStruk + " berhasil disimpan ke PostgreSQL (ID: " + generatedId + ")!");
                showAlert(Alert.AlertType.INFORMATION, "Sukses", "Transaksi berhasil diproses & disimpan ke PostgreSQL!\nTotal: Rp " + currentTotal);

                generateReceiptHtml(trx);

                handleClear();
                generateNewNoStruk();
            }
        } catch (SQLException e) {
            showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal menyimpan transaksi ke PostgreSQL: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @FXML
    private void handleCetakStruk() {
        Transaksi selected = transaksiTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih data transaksi di tabel untuk mencetak struk.");
            return;
        }
        generateReceiptHtml(selected);
    }

    private void generateReceiptHtml(Transaksi trx) {
        try (InputStream is = getClass().getResourceAsStream("/main/resources/struk.html")) {
            if (is == null) {
                showAlert(Alert.AlertType.ERROR, "Error", "Template struk.html tidak ditemukan.");
                return;
            }
            String template = new String(is.readAllBytes(), StandardCharsets.UTF_8);

            StringBuilder itemRows = new StringBuilder();
            if (trx.getListBarang() != null && !trx.getListBarang().isEmpty()) {
                for (Kartu k : trx.getListBarang()) {
                    itemRows.append("<tr>")
                            .append("<td>").append(k.getNamaItem())
                            .append("<span class='item-detail'>").append(k.getDetailItem()).append("</span></td>")
                            .append("<td class='text-center'>").append(k.getQty()).append("</td>")
                            .append("<td class='text-right'>Rp ").append(String.format("%,d", k.getHarga())).append("</td>")
                            .append("<td class='text-right'>Rp ").append(String.format("%,d", k.getSubtotal())).append("</td>")
                            .append("</tr>");
                }
            } else {
                itemRows.append("<tr>")
                        .append("<td>Paket Token Arcade<span class='item-detail'>Transaksi Langsung</span></td>")
                        .append("<td class='text-center'>1</td>")
                        .append("<td class='text-right'>Rp ").append(String.format("%,d", trx.getTotal())).append("</td>")
                        .append("<td class='text-right'>Rp ").append(String.format("%,d", trx.getTotal())).append("</td>")
                        .append("</tr>");
            }

            StringBuilder paymentDetail = new StringBuilder();
            if (trx instanceof TransaksiTunai tt) {
                paymentDetail.append("<tr><td>Bayar (Tunai)</td><td class='text-right'>Rp ").append(String.format("%,d", tt.getNominalBayar())).append("</td></tr>")
                             .append("<tr><td>Kembalian</td><td class='text-right'>Rp ").append(String.format("%,d", tt.getKembalian())).append("</td></tr>");
            } else if (trx instanceof TransaksiQR tq) {
                paymentDetail.append("<tr><td>Provider</td><td class='text-right'>").append(tq.getProvider()).append("</td></tr>")
                             .append("<tr><td>Remarks</td><td class='text-right'>").append(tq.getRemarks()).append("</td></tr>");
            }

            String html = template
                    .replace("{{NO_STRUK}}", trx.getNoStruk())
                    .replace("{{DATE}}", trx.getTanggalWaktu())
                    .replace("{{OPERATOR}}", trx.getNamaOperator())
                    .replace("{{TERMINAL}}", trx.getTerminalOperator())
                    .replace("{{ITEMS}}", itemRows.toString())
                    .replace("{{TOTAL}}", String.format("%,d", trx.getTotal()))
                    .replace("{{METODE}}", trx.getMetode())
                    .replace("{{PEMBAYARAN_DETAIL}}", paymentDetail.toString());

            File receiptFile = new File("struk_" + trx.getNoStruk() + ".html");
            try (PrintWriter pw = new PrintWriter(new FileWriter(receiptFile))) {
                pw.write(html);
            }

            lblStatus.setText("Struk berhasil dibuat: " + receiptFile.getAbsolutePath());

            if (Desktop.isDesktopSupported() && Desktop.getDesktop().isSupported(Desktop.Action.BROWSE)) {
                Desktop.getDesktop().browse(receiptFile.toURI());
            }
        } catch (IOException e) {
            showAlert(Alert.AlertType.ERROR, "Error", "Gagal mencetak struk: " + e.getMessage());
            e.printStackTrace();
        }
    }

    @Override
    public void cetakStruk() {
        handleCetakStruk();
    }

    @FXML
    private void handleDelete() {
        Transaksi selected = transaksiTable.getSelectionModel().getSelectedItem();
        if (selected == null) {
            showAlert(Alert.AlertType.WARNING, "Peringatan", "Pilih transaksi yang ingin dihapus dari riwayat.");
            return;
        }

        Alert alert = new Alert(Alert.AlertType.CONFIRMATION, "Hapus transaksi #" + selected.getNoStruk() + " dari PostgreSQL?", ButtonType.YES, ButtonType.NO);
        alert.showAndWait();

        if (alert.getResult() == ButtonType.YES) {
            try {
                if (transaksiDAO.deleteTransaksi(selected.getId())) {
                    refreshTransaksiTable();
                    lblStatus.setText("Transaksi #" + selected.getNoStruk() + " berhasil dihapus dari PostgreSQL.");
                }
            } catch (SQLException e) {
                showAlert(Alert.AlertType.ERROR, "Database Error", "Gagal menghapus: " + e.getMessage());
            }
        }
    }

    @FXML
    private void handleClear() {
        cartItems.clear();
        cartDisplayList.clear();
        currentTotal = 0;
        updateCartHeight();
        lblTotal.setText("TOTAL: Rp 0");
        bayarField.clear();
        lblKembalian.setText("");
        remarksField.clear();
        tunaiRadio.setSelected(true);
        transaksiTable.getSelectionModel().clearSelection();
    }

    private void showAlert(Alert.AlertType type, String title, String msg) {
        Alert alert = new Alert(type, msg, ButtonType.OK);
        alert.setTitle(title);
        alert.setHeaderText(null);
        alert.showAndWait();
    }
}
