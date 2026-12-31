package manajemenkeuangan.dao;

import java.sql.*;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.List;
import manajemenkeuangan.model.Transaction;

/** Akses tabel "transactions" (INNER JOIN ke budgets dan users). */
public class TransactionDAO {
    private static final String FROM = "FROM transactions t "
            + "INNER JOIN budgets b ON b.id_budget = t.id_budget "
            + "INNER JOIN users u ON u.id_user = t.id_user ";
    private static final String SELECT = "SELECT t.id_trx, t.id_budget, t.tanggal, t.jenis, b.kategori, "
            + "t.keterangan, t.nominal " + FROM;

    /** Hasil agregasi SQL. */
    public static class Ringkasan {
        public final int jumlah;
        public final double pemasukan;
        public final double pengeluaran;
        Ringkasan(int jumlah, double pemasukan, double pengeluaran) {
            this.jumlah = jumlah;
            this.pemasukan = pemasukan;
            this.pengeluaran = pengeluaran;
        }
        public double getSelisih() { return pemasukan - pengeluaran; }
    }

    public long insert(Connection conn, long idUser, Transaction trx) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("INSERT INTO transactions"
                + "(id_user, id_budget, jenis, keterangan, nominal, tanggal) VALUES (?,?,?,?,?,?)",
                Statement.RETURN_GENERATED_KEYS)) {
            isi(ps, idUser, trx.getIdBudget(), trx.getType(), trx.getDescription(), trx.getAmount(),
                    trx.getDate().toString());
            ps.executeUpdate();
            try (ResultSet rs = ps.getGeneratedKeys()) {
                rs.next();
                return rs.getLong(1);
            }
        }
    }

    public void update(Connection conn, Transaction trx) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("UPDATE transactions SET id_budget = ?, "
                + "keterangan = ?, nominal = ?, tanggal = ? WHERE id_trx = ?")) {
            isi(ps, trx.getIdBudget(), trx.getDescription(), trx.getAmount(), trx.getDate().toString(), trx.getId());
            ps.executeUpdate();
        }
    }

    public void delete(Connection conn, long idTrx) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement("DELETE FROM transactions WHERE id_trx = ?")) {
            ps.setLong(1, idTrx);
            ps.executeUpdate();
        }
    }

    public Transaction findById(Connection conn, long idUser, long idTrx) throws SQLException {
        List<Transaction> hasil = query(conn, SELECT + "WHERE t.id_user = ? AND t.id_trx = ?", idUser, idTrx);
        return hasil.isEmpty() ? null : hasil.get(0);
    }

    /** Pencarian LIKE pada keterangan, kategori, tanggal, dan nominal. */
    public List<Transaction> search(Connection conn, long idUser, String jenis, String keyword) throws SQLException {
        String k = "%" + keyword.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        return query(conn, SELECT + "WHERE t.id_user = ? AND t.jenis = ? AND ("
                + "t.keterangan LIKE ? ESCAPE '\\' OR b.kategori LIKE ? ESCAPE '\\' "
                + "OR t.tanggal LIKE ? ESCAPE '\\' OR CAST(CAST(t.nominal AS INTEGER) AS TEXT) LIKE ? ESCAPE '\\') "
                + "ORDER BY t.tanggal, t.id_trx", idUser, jenis, k, k, k, k);
    }

    /** mulai/akhir null = semua periode. */
    public List<Transaction> findByPeriode(Connection conn, long idUser, LocalDate mulai, LocalDate akhir)
            throws SQLException {
        return query(conn, SELECT + "WHERE t.id_user = ? AND t.tanggal BETWEEN ? AND ? "
                + "ORDER BY t.tanggal, t.id_trx", idUser, awal(mulai), ujung(akhir));
    }

    /** mulai/akhir null = semua periode; jenis null = semua jenis. */
    public List<Transaction> findByPeriodeDanJenis(Connection conn, long idUser, LocalDate mulai, LocalDate akhir, String jenis)
            throws SQLException {
        return query(conn, SELECT + "WHERE t.id_user = ? AND t.tanggal BETWEEN ? AND ? "
                + "AND (? IS NULL OR t.jenis = ?) "
                + "ORDER BY t.tanggal, t.id_trx", idUser, awal(mulai), ujung(akhir), jenis, jenis);
    }

    /** COUNT dan SUM langsung dari SQL. jenis/kategori null = semua. */
    public Ringkasan ringkasan(Connection conn, long idUser, String kategori, String keyword, String jenis,
                               LocalDate mulai, LocalDate akhir) throws SQLException {
        String k = "%" + keyword.trim().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
        String sql = "SELECT COUNT(*), "
                + "COALESCE(SUM(CASE WHEN t.jenis = 'Pemasukan' THEN t.nominal END), 0), "
                + "COALESCE(SUM(CASE WHEN t.jenis = 'Pengeluaran' THEN t.nominal END), 0) " + FROM
                + "WHERE t.id_user = ? AND t.tanggal BETWEEN ? AND ? "
                + "AND (? IS NULL OR b.kategori = ?) AND (? IS NULL OR t.jenis = ?) "
                + "AND (t.keterangan LIKE ? ESCAPE '\\' OR b.kategori LIKE ? ESCAPE '\\' "
                + "OR t.tanggal LIKE ? ESCAPE '\\' OR CAST(CAST(t.nominal AS INTEGER) AS TEXT) LIKE ? ESCAPE '\\')";
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            isi(ps, idUser, awal(mulai), ujung(akhir), kategori, kategori, jenis, jenis, k, k, k, k);
            try (ResultSet rs = ps.executeQuery()) {
                rs.next();
                return new Ringkasan(rs.getInt(1), rs.getDouble(2), rs.getDouble(3));
            }
        }
    }

    private static String awal(LocalDate d) { return d == null ? "0000-01-01" : d.toString(); }
    private static String ujung(LocalDate d) { return d == null ? "9999-12-31" : d.toString(); }

    private static void isi(PreparedStatement ps, Object... args) throws SQLException {
        for (int i = 0; i < args.length; i++) ps.setObject(i + 1, args[i]);
    }

    private List<Transaction> query(Connection conn, String sql, Object... args) throws SQLException {
        try (PreparedStatement ps = conn.prepareStatement(sql)) {
            isi(ps, args);
            try (ResultSet rs = ps.executeQuery()) {
                List<Transaction> hasil = new ArrayList<>();
                while (rs.next()) {
                    hasil.add(new Transaction(rs.getLong("id_trx"), rs.getLong("id_budget"),
                            LocalDate.parse(rs.getString("tanggal")), rs.getString("jenis"),
                            rs.getString("kategori"), rs.getString("keterangan"), rs.getDouble("nominal")));
                }
                return hasil;
            }
        }
    }
}
