package manajemenkeuangan.service;

import java.sql.Connection;
import java.sql.SQLException;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import manajemenkeuangan.config.KoneksiDB;
import manajemenkeuangan.dao.BudgetDAO;
import manajemenkeuangan.dao.PenggunaDAO;
import manajemenkeuangan.dao.TransactionDAO;
import manajemenkeuangan.model.Budget;
import manajemenkeuangan.model.Transaction;

/** Aturan bisnis transaksi dan anggaran. Setiap perubahan bersifat atomik. */
public class KeuanganService {
    private final TransactionDAO transactionDAO = new TransactionDAO();
    private final BudgetDAO budgetDAO = new BudgetDAO();
    private final PenggunaDAO penggunaDAO = new PenggunaDAO();

    public void catatTransaksi(long idUser, LocalDate tanggal, String jenis, String kategori,
                               String keterangan, double nominal) {
        validasi(tanggal, jenis, kategori, keterangan, nominal);
        KoneksiDB.inTransaction(conn -> {
            double saldoAwal = saldo(conn, idUser);
            Budget b = budgetDAO.cariAtauBuat(conn, idUser, kategori);
            // 1) simpan transaksi  2) potong sisa anggaran (keduanya commit atau keduanya rollback)
            transactionDAO.insert(conn, idUser,
                    new Transaction(0, b.getIdBudget(), tanggal, jenis, kategori, keterangan.trim(), nominal));
            if ("Pengeluaran".equals(jenis)) potongAnggaran(conn, b, nominal);
            cekSaldo(conn, idUser, saldoAwal);
            return null;
        });
    }

    public void ubahTransaksi(long idUser, long idTrx, LocalDate tanggal, String kategori,
                              String keterangan, double nominal) {
        KoneksiDB.inTransaction(conn -> {
            Transaction lama = wajibAda(conn, idUser, idTrx);
            validasi(tanggal, lama.getType(), kategori, keterangan, nominal);
            double saldoAwal = saldo(conn, idUser);
            kembalikanAnggaran(conn, idUser, lama);
            Budget b = budgetDAO.cariAtauBuat(conn, idUser, kategori);
            transactionDAO.update(conn, new Transaction(idTrx, b.getIdBudget(), tanggal, lama.getType(),
                    kategori, keterangan.trim(), nominal));
            if ("Pengeluaran".equals(lama.getType()) && idTrx > b.getIdTrxAwal()) potongAnggaran(conn, b, nominal);
            cekSaldo(conn, idUser, saldoAwal);
            return null;
        });
    }

    /** Void: menghapus transaksi sekaligus mengembalikan nominalnya ke sisa anggaran. */
    public void batalkanTransaksi(long idUser, long idTrx) {
        KoneksiDB.inTransaction(conn -> {
            Transaction lama = wajibAda(conn, idUser, idTrx);
            double saldoAwal = saldo(conn, idUser);
            kembalikanAnggaran(conn, idUser, lama);
            transactionDAO.delete(conn, idTrx);
            cekSaldo(conn, idUser, saldoAwal);
            return null;
        });
    }

    public List<Transaction> cari(long idUser, String jenis, String keyword) {
        return KoneksiDB.inTransaction(conn -> transactionDAO.search(conn, idUser, jenis, keyword));
    }

    public List<Transaction> riwayat(long idUser, LocalDate mulai, LocalDate akhir) {
        return KoneksiDB.inTransaction(conn -> transactionDAO.findByPeriode(conn, idUser, mulai, akhir));
    }

    public TransactionDAO.Ringkasan ringkasan(long idUser, LocalDate mulai, LocalDate akhir) {
        return KoneksiDB.inTransaction(conn ->
                transactionDAO.ringkasan(conn, idUser, null, "", null, mulai, akhir));
    }

    public List<Transaction> riwayatByJenis(long idUser, LocalDate mulai, LocalDate akhir, String jenis) {
        return KoneksiDB.inTransaction(conn -> transactionDAO.findByPeriodeDanJenis(conn, idUser, mulai, akhir, jenis));
    }

    public TransactionDAO.Ringkasan ringkasanByJenis(long idUser, LocalDate mulai, LocalDate akhir, String jenis) {
        return KoneksiDB.inTransaction(conn ->
                transactionDAO.ringkasan(conn, idUser, null, "", jenis, mulai, akhir));
    }

    public TransactionDAO.Ringkasan ringkasanCari(long idUser, String jenis, String keyword) {
        return KoneksiDB.inTransaction(conn ->
                transactionDAO.ringkasan(conn, idUser, null, keyword, jenis, null, null));
    }

    public double totalPengeluaran(long idUser, String kategori, LocalDate mulai, LocalDate akhir) {
        return KoneksiDB.inTransaction(conn ->
                transactionDAO.ringkasan(conn, idUser, kategori, "", "Pengeluaran", mulai, akhir).pengeluaran);
    }

    /** Anggaran kategori pengeluaran, dengan kunci nama kategori. */
    public Map<String, Budget> anggaran(long idUser) {
        return KoneksiDB.inTransaction(conn -> {
            Map<String, Budget> hasil = new LinkedHashMap<>();
            for (Budget b : budgetDAO.findAll(conn, idUser)) {
                if (Arrays.asList(BudgetDAO.KATEGORI_PENGELUARAN).contains(b.getKategori()))
                    hasil.put(b.getKategori(), b);
            }
            return hasil;
        });
    }

    public double uangSaku(long idUser) {
        return KoneksiDB.inTransaction(conn -> penggunaDAO.uangSaku(conn, idUser));
    }

    public void simpanAnggaran(long idUser, double uangSaku, Map<String, Double> batas) {
        double total = 0;
        for (double v : batas.values()) {
            if (!(v >= 0) || Double.isInfinite(v)) throw new IllegalArgumentException("Anggaran tidak valid.");
            total += v;
        }
        if (!(uangSaku >= 0) || Double.isInfinite(uangSaku))
            throw new IllegalArgumentException("Uang saku tidak valid.");
        if (uangSaku > 0 && total > uangSaku)
            throw new IllegalArgumentException("Total batas anggaran tidak boleh melebihi uang saku.");
        KoneksiDB.inTransaction(conn -> {
            penggunaDAO.simpanUangSaku(conn, idUser, uangSaku);
            for (Map.Entry<String, Double> e : batas.entrySet()) {
                budgetDAO.setBatas(conn, budgetDAO.cariAtauBuat(conn, idUser, e.getKey()).getIdBudget(), e.getValue());
            }
            return null;
        });
    }


    /** Menyimpan batas pengeluaran mingguan per pengguna. */
    public void simpanBatasMingguan(long idUser, double batas) {
        if (batas < 0 || Double.isInfinite(batas) || Double.isNaN(batas)) throw new IllegalArgumentException("Batas mingguan tidak valid.");
        KoneksiDB.inTransaction(conn -> {
            try (java.sql.PreparedStatement ps = conn.prepareStatement("INSERT INTO weekly_budgets(id_user,batas) VALUES(?,?) ON CONFLICT(id_user) DO UPDATE SET batas=excluded.batas")) {
                ps.setLong(1, idUser); ps.setDouble(2, batas); ps.executeUpdate();
            }
            return null;
        });
    }

    public double batasMingguan(long idUser) {
        return KoneksiDB.inTransaction(conn -> {
            try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT batas FROM weekly_budgets WHERE id_user=?")) {
                ps.setLong(1, idUser); try (java.sql.ResultSet rs = ps.executeQuery()) { return rs.next() ? rs.getDouble(1) : 0d; }
            }
        });
    }

    /** Menyimpan target dan progres tabungan pengguna. */
    public void simpanTargetTabungan(long idUser, String nama, double target, double terkumpul) {
        if (nama == null || nama.trim().isEmpty() || target <= 0 || terkumpul < 0 || Double.isInfinite(target) || Double.isInfinite(terkumpul))
            throw new IllegalArgumentException("Nama dan nominal target tabungan harus valid.");
        KoneksiDB.inTransaction(conn -> {
            try (java.sql.PreparedStatement ps = conn.prepareStatement("INSERT INTO savings_goals(id_user,nama,target,terkumpul) VALUES(?,?,?,?) ON CONFLICT(id_user) DO UPDATE SET nama=excluded.nama,target=excluded.target,terkumpul=excluded.terkumpul")) {
                ps.setLong(1,idUser); ps.setString(2,nama.trim()); ps.setDouble(3,target); ps.setDouble(4,terkumpul); ps.executeUpdate();
            }
            return null;
        });
    }

    public double[] targetTabungan(long idUser) {
        return KoneksiDB.inTransaction(conn -> {
            try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT target,terkumpul FROM savings_goals WHERE id_user=?")) {
                ps.setLong(1,idUser); try (java.sql.ResultSet rs=ps.executeQuery()) { return rs.next() ? new double[]{rs.getDouble(1),rs.getDouble(2)} : new double[]{0,0}; }
            }
        });
    }

    /** Nama target tabungan yang tersimpan; "Tabungan" bila belum ada. */
    public String namaTargetTabungan(long idUser) {
        return KoneksiDB.inTransaction(conn -> {
            try (java.sql.PreparedStatement ps = conn.prepareStatement("SELECT nama FROM savings_goals WHERE id_user=?")) {
                ps.setLong(1,idUser); try (java.sql.ResultSet rs=ps.executeQuery()) { return rs.next() ? rs.getString(1) : "Tabungan"; }
            }
        });
    }

    private void potongAnggaran(Connection conn, Budget b, double nominal) throws SQLException {
        // baca ulang karena sisa bisa berubah di transaksi database yang sama
        Budget kini = budgetDAO.cariAtauBuat(conn, b.getIdUser(), b.getKategori());
        if (kini.getBatas() > 0 && nominal > kini.getSisa() + 0.005)
            throw new IllegalStateException("Pengeluaran melebihi sisa anggaran " + kini.getKategori()
                    + ". Transaksi dibatalkan (rollback).");
        budgetDAO.updateSisaAnggaran(conn, kini.getIdBudget(), -nominal);
    }

    private void kembalikanAnggaran(Connection conn, long idUser, Transaction t) throws SQLException {
        if (!"Pengeluaran".equals(t.getType())) return;
        Budget b = budgetDAO.cariAtauBuat(conn, idUser, t.getCategory());
        if (t.getId() > b.getIdTrxAwal()) budgetDAO.updateSisaAnggaran(conn, b.getIdBudget(), t.getAmount());
    }

    private Transaction wajibAda(Connection conn, long idUser, long idTrx) throws SQLException {
        Transaction t = transactionDAO.findById(conn, idUser, idTrx);
        if (t == null) throw new IllegalStateException("Transaksi tidak ditemukan.");
        return t;
    }

    private double saldo(Connection conn, long idUser) throws SQLException {
        return transactionDAO.ringkasan(conn, idUser, null, "", null, null, null).getSelisih();
    }

    private void cekSaldo(Connection conn, long idUser, double saldoAwal) throws SQLException {
        double kini = saldo(conn, idUser);
        if (kini < -0.005 && kini < saldoAwal)
            throw new IllegalStateException("Saldo tidak mencukupi. Perubahan dibatalkan (rollback).");
    }

    private void validasi(LocalDate tanggal, String jenis, String kategori, String keterangan, double nominal) {
        String[] boleh = "Pemasukan".equals(jenis) ? BudgetDAO.KATEGORI_PEMASUKAN
                : "Pengeluaran".equals(jenis) ? BudgetDAO.KATEGORI_PENGELUARAN : new String[0];
        if (tanggal == null || keterangan == null || keterangan.trim().isEmpty()
                || !Arrays.asList(boleh).contains(kategori) || !(nominal > 0) || Double.isInfinite(nominal))
            throw new IllegalArgumentException("Periksa tanggal, kategori, keterangan, dan nominal.");
    }
}
