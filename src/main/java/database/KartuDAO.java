package main.java.database;

import com.struk.Kartu;
import com.struk.TokenBonus;
import com.struk.TokenReguler;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class KartuDAO {

    public List<Kartu> getAllKartu() throws SQLException {
        List<Kartu> list = new ArrayList<>();
        String query = "SELECT k.id, k.nama_item, k.jenis_kartu, k.harga, k.qty, "
                + "tr.jumlah_token, tb.jenis_promo, tb.bonus_token "
                + "FROM kartu k "
                + "LEFT JOIN token_reguler tr ON k.id = tr.token_reguler_id "
                + "LEFT JOIN token_bonus tb ON k.id = tb.token_bonus_id "
                + "ORDER BY k.id";

        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                list.add(mapRow(rs));
            }
        }
        return list;
    }

    public Kartu getKartuById(int id) throws SQLException {
        String query = "SELECT k.id, k.nama_item, k.jenis_kartu, k.harga, k.qty, "
                + "tr.jumlah_token, tb.jenis_promo, tb.bonus_token "
                + "FROM kartu k "
                + "LEFT JOIN token_reguler tr ON k.id = tr.token_reguler_id "
                + "LEFT JOIN token_bonus tb ON k.id = tb.token_bonus_id "
                + "WHERE k.id = ?";

        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return mapRow(rs);
                }
            }
        }
        return null;
    }

    private Kartu mapRow(ResultSet rs) throws SQLException {
        int id = rs.getInt("id");
        String nama = rs.getString("nama_item");
        String jenis = rs.getString("jenis_kartu");
        int harga = rs.getInt("harga");
        int qty = rs.getInt("qty");

        if ("Reguler".equalsIgnoreCase(jenis)) {
            int jmlToken = rs.getInt("jumlah_token");
            return new TokenReguler(id, nama, harga, qty, jmlToken);
        } else {
            String promo = rs.getString("jenis_promo");
            int bonus = rs.getInt("bonus_token");
            return new TokenBonus(id, nama, harga, qty, promo != null ? promo : "-", bonus);
        }
    }

    public int insertKartu(Kartu k) throws SQLException {
        String kartuSql = "INSERT INTO kartu (nama_item, jenis_kartu, harga, qty) VALUES (?, ?, ?, ?)";
        String regulerSql = "INSERT INTO token_reguler (token_reguler_id, jumlah_token) VALUES (?, ?)";
        String bonusSql = "INSERT INTO token_bonus (token_bonus_id, jenis_promo, bonus_token) VALUES (?, ?, ?)";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(kartuSql, Statement.RETURN_GENERATED_KEYS)) {
                pstmt.setString(1, k.getNamaItem());
                pstmt.setString(2, k instanceof TokenBonus ? "Bonus" : "Reguler");
                pstmt.setInt(3, k.getHarga());
                pstmt.setInt(4, k.getQty());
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
                k.setId(generatedId);

                if (k instanceof TokenReguler tr) {
                    try (PreparedStatement rStmt = conn.prepareStatement(regulerSql)) {
                        rStmt.setInt(1, generatedId);
                        rStmt.setInt(2, tr.getJumlahToken());
                        rStmt.executeUpdate();
                    }
                } else if (k instanceof TokenBonus tb) {
                    try (PreparedStatement bStmt = conn.prepareStatement(bonusSql)) {
                        bStmt.setInt(1, generatedId);
                        bStmt.setString(2, tb.getJenisPromo());
                        bStmt.setInt(3, tb.getBonusToken());
                        bStmt.executeUpdate();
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

    public boolean updateKartu(Kartu k) throws SQLException {
        String kartuSql = "UPDATE kartu SET nama_item=?, jenis_kartu=?, harga=?, qty=? WHERE id=?";

        try (Connection conn = PostgreSQLConnection.getConnection()) {
            conn.setAutoCommit(false);
            try (PreparedStatement pstmt = conn.prepareStatement(kartuSql)) {
                pstmt.setString(1, k.getNamaItem());
                pstmt.setString(2, k instanceof TokenBonus ? "Bonus" : "Reguler");
                pstmt.setInt(3, k.getHarga());
                pstmt.setInt(4, k.getQty());
                pstmt.setInt(5, k.getId());
                int affected = pstmt.executeUpdate();

                if (affected == 0) {
                    conn.rollback();
                    return false;
                }

                if (k instanceof TokenReguler tr) {
                    try (PreparedStatement delB = conn.prepareStatement("DELETE FROM token_bonus WHERE token_bonus_id=?")) {
                        delB.setInt(1, k.getId());
                        delB.executeUpdate();
                    }
                    int upd;
                    try (PreparedStatement updR = conn.prepareStatement("UPDATE token_reguler SET jumlah_token=? WHERE token_reguler_id=?")) {
                        updR.setInt(1, tr.getJumlahToken());
                        updR.setInt(2, k.getId());
                        upd = updR.executeUpdate();
                    }
                    if (upd == 0) {
                        try (PreparedStatement insR = conn.prepareStatement("INSERT INTO token_reguler (token_reguler_id, jumlah_token) VALUES (?, ?)")) {
                            insR.setInt(1, k.getId());
                            insR.setInt(2, tr.getJumlahToken());
                            insR.executeUpdate();
                        }
                    }
                } else if (k instanceof TokenBonus tb) {
                    try (PreparedStatement delR = conn.prepareStatement("DELETE FROM token_reguler WHERE token_reguler_id=?")) {
                        delR.setInt(1, k.getId());
                        delR.executeUpdate();
                    }
                    int upd;
                    try (PreparedStatement updB = conn.prepareStatement("UPDATE token_bonus SET jenis_promo=?, bonus_token=? WHERE token_bonus_id=?")) {
                        updB.setString(1, tb.getJenisPromo());
                        updB.setInt(2, tb.getBonusToken());
                        updB.setInt(3, k.getId());
                        upd = updB.executeUpdate();
                    }
                    if (upd == 0) {
                        try (PreparedStatement insB = conn.prepareStatement("INSERT INTO token_bonus (token_bonus_id, jenis_promo, bonus_token) VALUES (?, ?, ?)")) {
                            insB.setInt(1, k.getId());
                            insB.setString(2, tb.getJenisPromo());
                            insB.setInt(3, tb.getBonusToken());
                            insB.executeUpdate();
                        }
                    }
                }

                conn.commit();
                return true;
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        }
    }

    public boolean deleteKartu(int id) throws SQLException {
        String sql = "DELETE FROM kartu WHERE id=?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }
}
