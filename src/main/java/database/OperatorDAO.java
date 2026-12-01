package main.java.database;

import com.struk.Operator;
import java.sql.Connection;
import java.sql.PreparedStatement;
import java.sql.ResultSet;
import java.sql.SQLException;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.List;

public class OperatorDAO {

    public List<Operator> getAllOperators() throws SQLException {
        List<Operator> list = new ArrayList<>();
        String query = "SELECT id, nama_operator, terminal FROM operator ORDER BY id";

        try (Connection conn = PostgreSQLConnection.getConnection();
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery(query)) {

            while (rs.next()) {
                list.add(new Operator(rs.getInt("id"), rs.getString("nama_operator"), rs.getString("terminal")));
            }
        }
        return list;
    }

    public Operator getOperatorById(int id) throws SQLException {
        String query = "SELECT id, nama_operator, terminal FROM operator WHERE id = ?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(query)) {
            pstmt.setInt(1, id);
            try (ResultSet rs = pstmt.executeQuery()) {
                if (rs.next()) {
                    return new Operator(rs.getInt("id"), rs.getString("nama_operator"), rs.getString("terminal"));
                }
            }
        }
        return null;
    }

    public int insertOperator(Operator op) throws SQLException {
        String sql = "INSERT INTO operator (nama_operator, terminal) VALUES (?, ?)";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, op.getNamaOperator());
            pstmt.setString(2, op.getTerminal());
            pstmt.executeUpdate();
            try (ResultSet rs = pstmt.getGeneratedKeys()) {
                if (rs.next()) {
                    int id = rs.getInt(1);
                    op.setId(id);
                    return id;
                }
            }
        }
        return -1;
    }

    public boolean updateOperator(Operator op) throws SQLException {
        String sql = "UPDATE operator SET nama_operator=?, terminal=? WHERE id=?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, op.getNamaOperator());
            pstmt.setString(2, op.getTerminal());
            pstmt.setInt(3, op.getId());
            return pstmt.executeUpdate() > 0;
        }
    }

    public boolean deleteOperator(int id) throws SQLException {
        String sql = "DELETE FROM operator WHERE id=?";
        try (Connection conn = PostgreSQLConnection.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            return pstmt.executeUpdate() > 0;
        }
    }
}
