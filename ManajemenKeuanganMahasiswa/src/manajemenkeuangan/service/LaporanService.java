package manajemenkeuangan.service;

import java.io.BufferedWriter;
import java.io.File;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeParseException;
import java.util.List;
import manajemenkeuangan.model.Transaction;
import manajemenkeuangan.dao.TransactionDAO;

/** Laporan riwayat transaksi per periode: filter tanggal, ekspor CSV, dan ekspor PDF. */
public class LaporanService {
    private final KeuanganService keuanganService = new KeuanganService();

    /** Isi satu laporan: baris riwayat + ringkasan agregasi pada periode yang sama. */
    public static class Laporan {
        public final List<Transaction> baris;
        public final TransactionDAO.Ringkasan ringkasan;
        public Laporan(List<Transaction> baris, TransactionDAO.Ringkasan ringkasan) {
            this.baris = baris;
            this.ringkasan = ringkasan;
        }
    }

    /**
     * Memvalidasi input tanggal dari form (format yyyy-MM-dd).
     * Keduanya kosong = semua data -> {null, null}.
     * @return array {mulai, akhir}
     * @throws IllegalArgumentException bila format salah, hanya satu terisi, atau akhir < mulai
     */
    public LocalDate[] validasiPeriode(String tglMulai, String tglAkhir) {
        boolean kosongMulai = tglMulai == null || tglMulai.trim().isEmpty();
        boolean kosongAkhir = tglAkhir == null || tglAkhir.trim().isEmpty();
        if (kosongMulai && kosongAkhir) return new LocalDate[]{null, null};
        if (kosongMulai || kosongAkhir)
            throw new IllegalArgumentException("Isi tanggal mulai dan tanggal akhir, atau kosongkan keduanya.");
        LocalDate mulai;
        LocalDate akhir;
        try {
            mulai = LocalDate.parse(tglMulai.trim());
            akhir = LocalDate.parse(tglAkhir.trim());
        } catch (DateTimeParseException e) {
            throw new IllegalArgumentException("Format tanggal harus YYYY-MM-DD (contoh 2026-12-01).");
        }
        if (akhir.isBefore(mulai))
            throw new IllegalArgumentException("Tanggal akhir tidak boleh sebelum tanggal mulai.");
        return new LocalDate[]{mulai, akhir};
    }

    public Laporan getLaporan(long idUser, LocalDate mulai, LocalDate akhir) {
        return new Laporan(keuanganService.riwayat(idUser, mulai, akhir),
                keuanganService.ringkasan(idUser, mulai, akhir));
    }

    /** Mengekspor laporan ke CSV (UTF-8 + BOM, pemisah titik koma agar terbuka rapi di Excel Indonesia). */
    public int eksporLaporanCsv(long idUser, LocalDate mulai, LocalDate akhir, File file) throws IOException {
        Laporan lap = getLaporan(idUser, mulai, akhir);
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                Files.newOutputStream(file.toPath()), StandardCharsets.UTF_8))) {
            w.write((char) 0xFEFF); // BOM UTF-8 agar Excel mengenali encoding
            w.write("Tanggal;Jenis;Kategori;Keterangan;Nominal");
            w.newLine();
            for (Transaction t : lap.baris) {
                w.write(String.join(";", csv(t.getDate().toString()), csv(t.getType()),
                        csv(t.getCategory()), csv(t.getDescription()),
                        formatAngka(t.getAmount())));
                w.newLine();
            }
            w.newLine();
            w.write("Periode;" + csv(labelPeriode(mulai, akhir))); w.newLine();
            w.write("Total Transaksi;" + lap.ringkasan.jumlah); w.newLine();
            w.write("Total Pemasukan;" + formatAngka(lap.ringkasan.pemasukan)); w.newLine();
            w.write("Total Pengeluaran;" + formatAngka(lap.ringkasan.pengeluaran)); w.newLine();
            w.write("Selisih;" + formatAngka(lap.ringkasan.getSelisih())); w.newLine();
        }
        return lap.baris.size();
    }

    /** Mengekspor laporan ke PDF memakai API iText (lib/itext-2.1.7.jar). */
    public int eksporLaporanPdf(long idUser, String username, LocalDate mulai, LocalDate akhir, File file) throws IOException {
        Laporan lap = getLaporan(idUser, mulai, akhir);
        PdfLaporanWriter.tulis(file, username, labelPeriode(mulai, akhir), lap);
        return lap.baris.size();
    }

    private static String normalisasiJenis(String jenis) {
        if (jenis == null || jenis.trim().isEmpty() || "Semua".equalsIgnoreCase(jenis.trim())) {
            return null;
        }
        if ("Pemasukan".equalsIgnoreCase(jenis.trim())) {
            return "Pemasukan";
        }
        if ("Pengeluaran".equalsIgnoreCase(jenis.trim())) {
            return "Pengeluaran";
        }
        throw new IllegalArgumentException("Jenis laporan harus Pemasukan, Pengeluaran, atau Semua.");
    }

    /** Mengambil laporan terfilter berdasarkan jenis ("Pemasukan", "Pengeluaran", atau null/Semua). */
    public Laporan getLaporan(long idUser, LocalDate mulai, LocalDate akhir, String jenis) {
        String j = normalisasiJenis(jenis);
        if (j == null) {
            return getLaporan(idUser, mulai, akhir);
        }
        return new Laporan(keuanganService.riwayatByJenis(idUser, mulai, akhir, j),
                keuanganService.ringkasanByJenis(idUser, mulai, akhir, j));
    }

    /** Mengekspor laporan CSV terpisah berdasarkan jenis ("Pemasukan", "Pengeluaran", atau null/Semua). */
    public int eksporLaporanCsv(long idUser, LocalDate mulai, LocalDate akhir, String jenis, File file) throws IOException {
        String j = normalisasiJenis(jenis);
        if (j == null) {
            return eksporLaporanCsv(idUser, mulai, akhir, file);
        }
        Laporan lap = getLaporan(idUser, mulai, akhir, j);
        try (BufferedWriter w = new BufferedWriter(new OutputStreamWriter(
                Files.newOutputStream(file.toPath()), StandardCharsets.UTF_8))) {
            w.write((char) 0xFEFF); // BOM UTF-8 agar Excel mengenali encoding
            w.write("Tanggal;Jenis;Kategori;Keterangan;Nominal");
            w.newLine();
            for (Transaction t : lap.baris) {
                w.write(String.join(";", csv(t.getDate().toString()), csv(t.getType()),
                        csv(t.getCategory()), csv(t.getDescription()),
                        formatAngka(t.getAmount())));
                w.newLine();
            }
            w.newLine();
            w.write("Jenis Laporan;" + csv(j)); w.newLine();
            w.write("Periode;" + csv(labelPeriode(mulai, akhir))); w.newLine();
            w.write("Total Transaksi;" + lap.ringkasan.jumlah); w.newLine();
            if ("Pemasukan".equals(j)) {
                w.write("Total Pemasukan;" + formatAngka(lap.ringkasan.pemasukan)); w.newLine();
            } else {
                w.write("Total Pengeluaran;" + formatAngka(lap.ringkasan.pengeluaran)); w.newLine();
            }
        }
        return lap.baris.size();
    }

    /** Mengekspor laporan PDF terpisah berdasarkan jenis ("Pemasukan", "Pengeluaran", atau null/Semua). */
    public int eksporLaporanPdf(long idUser, String username, LocalDate mulai, LocalDate akhir, String jenis, File file) throws IOException {
        String j = normalisasiJenis(jenis);
        if (j == null) {
            return eksporLaporanPdf(idUser, username, mulai, akhir, file);
        }
        Laporan lap = getLaporan(idUser, mulai, akhir, j);
        PdfLaporanWriter.tulis(file, username, labelPeriode(mulai, akhir), j, lap);
        return lap.baris.size();
    }

    static String labelPeriode(LocalDate mulai, LocalDate akhir) {
        return mulai == null ? "Semua periode" : mulai + " s/d " + akhir;
    }

    static String formatAngka(double v) {
        return v == Math.rint(v) ? String.valueOf((long) v) : String.valueOf(v);
    }

    /** Escape CSV (titik koma, kutip, baris baru) + cegah formula injection di Excel. */
    static String csv(String s) {
        if (s == null) return "";
        String v = s;
        if (!v.isEmpty() && "=+-@\t\r".indexOf(v.charAt(0)) >= 0) v = "'" + v;
        if (v.contains(";") || v.contains("\"") || v.contains("\n") || v.contains("\r"))
            v = "\"" + v.replace("\"", "\"\"") + "\"";
        return v;
    }
}
