package manajemenkeuangan.dao;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;
import manajemenkeuangan.model.Budget;

/** Akses tabel "budgets". */
public class BudgetDAO {
    public static final String[] KATEGORI_PEMASUKAN = {"Kiriman orang tua", "Beasiswa", "Lainnya"};
    public static final String[] KATEGORI_PENGELUARAN = {"Konsumtif", "Nonkonsumtif"};

    public void buatDefault(Connection conn, long idUser) throws SQLException {
        for (String k : KATEGORI_PEMASUKAN) cariAtauBuat(conn, idUser, k);
        for (String k : KATEGORI_PENGELUARAN) cariAtauBuat(conn, idUser, k);
    }

    public Budget cariAtauBuat(Connection conn, long idUser, String kategori) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "INSERT OR IGNORE INTO budgets(id_user, kategori) VALUES (?,?)")) {
            ps.setLong(1, idUser);
            ps.setString(2, kategori);
            ps.executeUpdate();
        }
        for (Budget b : findAll(conn, idUser)) {
            if (b.getKategori().equals(kategori)) return b;
        }
        throw new SQLException("Kategori anggaran tidak ditemukan: " + kategori);
    }

    public List<Budget> findAll(Connection conn, long idUser) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "SELECT * FROM budgets WHERE id_user = ? ORDER BY id_budget")) {
            ps.setLong(1, idUser);
            try (ResultSet rs = ps.executeQuery()) {
                List<Budget> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(new Budget(rs.getLong("id_budget"), idUser, rs.getString("kategori"),
                            rs.getDouble("batas_anggaran"), rs.getDouble("sisa_anggaran"),
                            rs.getLong("id_trx_awal")));
                }
                return hasil;
            }
        }
    }

    /** Menetapkan batas baru: periode anggaran dimulai lagi dan sisa = batas. */
    public void setBatas(Connection conn, long idBudget, double batas) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE budgets SET batas_anggaran = ?, sisa_anggaran = ?, "
                + "id_trx_awal = (SELECT COALESCE(MAX(id_trx), 0) FROM transactions) WHERE id_budget = ?")) {
            ps.setDouble(1, batas);
            ps.setDouble(2, batas);
            ps.setLong(3, idBudget);
            ps.executeUpdate();
        }
    }

    /** delta negatif memotong sisa, delta positif mengembalikan (maksimal sebesar batas). */
    public void updateSisaAnggaran(Connection conn, long idBudget, double delta) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(
                "UPDATE budgets SET sisa_anggaran = MIN(batas_anggaran, sisa_anggaran + ?) "
                + "WHERE id_budget = ? AND batas_anggaran > 0")) {
            ps.setDouble(1, delta);
            ps.setLong(2, idBudget);
            ps.executeUpdate();
        }
    }
}
