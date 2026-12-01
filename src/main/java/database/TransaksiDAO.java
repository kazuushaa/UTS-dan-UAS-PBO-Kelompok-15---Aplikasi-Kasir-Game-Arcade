package main.java.database;

import com.struk.Kartu;
import com.struk.Operator;
import com.struk.Transaksi;
import com.struk.TransaksiQR;
import com.struk.TransaksiTunai;
import java.sql.Array;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class TransaksiDAO {

    private final OperatorDAO operatorDAO = new OperatorDAO();
    private final KartuDAO kartuDAO = new KartuDAO();

    public List<Transaksi> getAllTransaksi() throws SQLException {
        List<Transaksi> list = new ArrayList<>();
        String query = "SELECT t.id, t.no_struk, t.jenis_transaksi, t.total, t.operator_id, t.list_barang, "
                + "tt.nominal_bayar, tt.kembalian, tq.provider, tq.remarks "
                + "FROM transaksi t "
                + "LEFT JOIN transaksi_tunai tt ON t.id = tt.transaksi_tunai_id "
                + "LEFT JOIN transaksi_qr tq ON t.id = tq.transaksi_qr_id "
                + "ORDER BY t.id";

        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                int id = rs.getInt("id");
                String noStruk = rs.getString("no_struk");
                String jenis = rs.getString("jenis_transaksi");
                int total = rs.getInt("total");
                int operatorId = rs.getInt("operator_id");

                Operator op = operatorDAO.getOperatorById(operatorId);
                Transaksi trx;

                if ("Tunai".equalsIgnoreCase(jenis)) {
                    int bayar = rs.getInt("nominal_bayar");
                    int kembalian = rs.getInt("kembalian");
                    TransaksiTunai tunai = new TransaksiTunai(id, noStruk, bayar);
                    tunai.setKembalian(kembalian);
                    trx = tunai;
                } else {
                    String provider = rs.getString("provider");
                    String remarks = rs.getString("remarks");
                    trx = new TransaksiQR(id, noStruk, provider != null ? provider : "QRIS", remarks != null ? remarks : "");
                }

                trx.setTotal(total);
                trx.setObjOperator(op);
                trx.setMetode(jenis);

                Array listBarangArr = rs.getArray("list_barang");
                if (listBarangArr != null) {
                    Integer[] itemIds = (Integer[]) listBarangArr.getArray();
                    for (Integer kId : itemIds) {
                        if (kId != null) {
                            Kartu k = kartuDAO.getKartuById(kId);
                            if (k != null) {
                                trx.tambahBarang(k);
                            }
                        }
                    }
                }
                list.add(trx);
            }
        }
        return list;
    }

    public int insertTransaksi(Transaksi trx) throws SQLException {
        String trxSql = "INSERT INTO transaksi (no_struk, jenis_transaksi, total, operator_id, list_barang) VALUES (?, ?, ?, ?, ?)";
        String tunaiSql = "INSERT INTO transaksi_tunai (transaksi_tunai_id, nominal_bayar, kembalian) VALUES (?, ?, ?)";
        String qrSql = "INSERT INTO transaksi_qr (transaksi_qr_id, provider, remarks) VALUES (?, ?, ?)";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(trxSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, trx.getNoStruk());
                String jenis = (trx instanceof TransaksiTunai) ? "Tunai" : "QRIS";
                pstmt.setString(2, jenis);
                pstmt.setInt(3, trx.getTotal());
                int opId = (trx.getObjOperator() != null && trx.getObjOperator().getId() > 0) ? trx.getObjOperator().getId() : 1;
                pstmt.setInt(4, opId);

                List<Integer> ids = new ArrayList<>();
                for (Kartu k : trx.getListBarang()) {
                    if (k.getId() > 0) ids.add(k.getId());
                }
                if (ids.isEmpty()) ids.add(1);
                Array sqlArray = conn.createArrayOf("integer", ids.toArray(new Integer[0]));
                pstmt.setArray(5, sqlArray);

                pstmt.executeUpdate();

                int generatedId = -1;
                try (ResultSet rs = pstmt.getGeneratedKeys()) {
                    if (rs.next()) {
                        generatedId = rs.getInt(1);
                    }
                }

                if (generatedId == -1) {
                    conn.rollback();
                    return -1;
                }
                trx.setId(generatedId);

                if (trx instanceof TransaksiTunai tt) {
                    try (PreparedStatement tStmt = conn.prepareStatement(tunaiSql)) {
                        tStmt.setInt(1, generatedId);
                        tStmt.setInt(2, tt.getNominalBayar());
                        tStmt.setInt(3, tt.getKembalian());
                        tStmt.executeUpdate();
                    }
                } else if (trx instanceof TransaksiQR tq) {
                    try (PreparedStatement qStmt = conn.prepareStatement(qrSql)) {
                        qStmt.setInt(1, generatedId);
                        qStmt.setString(2, tq.getProvider());
                        qStmt.setString(3, tq.getRemarks());
                        qStmt.executeUpdate();
                    }
                }

                conn.commit();
                return generatedId;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public boolean deleteTransaksi(int id) throws SQLException {
        String sql = "DELETE FROM transaksi WHERE id=?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }

    public String getNextNoStruk() {
        try {
            List<Transaksi> list = getAllTransaksi();
            int max = 0;
            for (Transaksi t : list) {
                try {
                    int num = Integer.parseInt(t.getNoStruk().replaceAll("\\D", ""));
                    if (num > max) max = num;
                } catch (Exception ignored) {}
            }
            return String.format("%03d", max + 1);
        } catch (SQLException e) {
            return "001";
        }
    }
}
