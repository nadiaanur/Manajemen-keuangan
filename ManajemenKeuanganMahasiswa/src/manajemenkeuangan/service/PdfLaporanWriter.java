package manajemenkeuangan.service;

import com.lowagie.text.Document;
import com.lowagie.text.DocumentException;
import com.lowagie.text.Element;
import com.lowagie.text.Font;
import com.lowagie.text.FontFactory;
import com.lowagie.text.PageSize;
import com.lowagie.text.Paragraph;
import com.lowagie.text.Phrase;
import com.lowagie.text.pdf.PdfPCell;
import com.lowagie.text.pdf.PdfPTable;
import com.lowagie.text.pdf.PdfWriter;
import java.awt.Color;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.text.NumberFormat;
import java.time.LocalDate;
import java.util.Locale;
import manajemenkeuangan.model.Transaction;

/** Pembuat file PDF laporan (OpenPDF). Dipisah agar dependensi OpenPDF terkumpul di satu kelas. */
class PdfLaporanWriter {
    static void tulis(File file, String username, String periode, LaporanService.Laporan lap) throws IOException {
        NumberFormat rp = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        Font judul = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
        Font tebal = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
        Font head = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Font.NORMAL, Color.WHITE);
        Font sel = FontFactory.getFont(FontFactory.HELVETICA, 9);

        Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        try (FileOutputStream out = new FileOutputStream(file)) {
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph("Laporan Keuangan Mahasiswa", judul));
            doc.add(new Paragraph("Pengguna : " + username, normal));
            doc.add(new Paragraph("Periode  : " + periode, normal));
            doc.add(new Paragraph("Dicetak  : " + LocalDate.now(), normal));
            doc.add(new Paragraph(" "));

            PdfPTable tabel = new PdfPTable(new float[]{1.3f, 1.3f, 1.7f, 3.2f, 1.8f});
            tabel.setWidthPercentage(100);
            tabel.setHeaderRows(1);
            for (String h : new String[]{"Tanggal", "Jenis", "Kategori", "Keterangan", "Nominal"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, head));
                c.setBackgroundColor(new Color(0, 104, 105));
                c.setPadding(5);
                tabel.addCell(c);
            }
            for (Transaction t : lap.baris) {
                Font f = sel;
                tabel.addCell(sel(t.getDate().toString(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(t.getType(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(t.getCategory(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(t.getDescription(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(rp.format(t.getAmount()), f, Element.ALIGN_RIGHT));
            }
            if (lap.baris.isEmpty()) {
                PdfPCell kosong = new PdfPCell(new Phrase("Tidak ada transaksi pada periode ini.", sel));
                kosong.setColspan(5);
                kosong.setPadding(8);
                tabel.addCell(kosong);
            }
            doc.add(tabel);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Ringkasan", tebal));
            doc.add(new Paragraph("Total transaksi    : " + lap.ringkasan.jumlah, normal));
            doc.add(new Paragraph("Total pemasukan    : " + rp.format(lap.ringkasan.pemasukan), normal));
            doc.add(new Paragraph("Total pengeluaran  : " + rp.format(lap.ringkasan.pengeluaran), normal));
            doc.add(new Paragraph("Selisih            : " + rp.format(lap.ringkasan.getSelisih()), tebal));
            doc.close();
        } catch (DocumentException e) {
            throw new IOException("Gagal membuat PDF: " + e.getMessage(), e);
        }
    }

    static void tulis(File file, String username, String periode, String jenis, LaporanService.Laporan lap) throws IOException {
        if (jenis == null || jenis.trim().isEmpty()) {
            tulis(file, username, periode, lap);
            return;
        }
        NumberFormat rp = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        Font judul = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 16);
        Font normal = FontFactory.getFont(FontFactory.HELVETICA, 10);
        Font tebal = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 10);
        Font head = FontFactory.getFont(FontFactory.HELVETICA_BOLD, 9, Font.NORMAL, Color.WHITE);
        Font sel = FontFactory.getFont(FontFactory.HELVETICA, 9);

        Document doc = new Document(PageSize.A4.rotate(), 36, 36, 36, 36);
        try (FileOutputStream out = new FileOutputStream(file)) {
            PdfWriter.getInstance(doc, out);
            doc.open();
            doc.add(new Paragraph("Laporan " + jenis + " Mahasiswa", judul));
            doc.add(new Paragraph("Pengguna : " + username, normal));
            doc.add(new Paragraph("Jenis    : " + jenis, normal));
            doc.add(new Paragraph("Periode  : " + periode, normal));
            doc.add(new Paragraph("Dicetak  : " + LocalDate.now(), normal));
            doc.add(new Paragraph(" "));

            PdfPTable tabel = new PdfPTable(new float[]{1.3f, 1.3f, 1.7f, 3.2f, 1.8f});
            tabel.setWidthPercentage(100);
            tabel.setHeaderRows(1);
            for (String h : new String[]{"Tanggal", "Jenis", "Kategori", "Keterangan", "Nominal"}) {
                PdfPCell c = new PdfPCell(new Phrase(h, head));
                c.setBackgroundColor(new Color(0, 104, 105));
                c.setPadding(5);
                tabel.addCell(c);
            }
            for (Transaction t : lap.baris) {
                Font f = sel;
                tabel.addCell(sel(t.getDate().toString(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(t.getType(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(t.getCategory(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(t.getDescription(), f, Element.ALIGN_LEFT));
                tabel.addCell(sel(rp.format(t.getAmount()), f, Element.ALIGN_RIGHT));
            }
            if (lap.baris.isEmpty()) {
                PdfPCell kosong = new PdfPCell(new Phrase(
                        "Tidak ada transaksi " + jenis.toLowerCase() + " pada periode ini.", sel));
                kosong.setColspan(5);
                kosong.setPadding(8);
                tabel.addCell(kosong);
            }
            doc.add(tabel);

            doc.add(new Paragraph(" "));
            doc.add(new Paragraph("Ringkasan", tebal));
            doc.add(new Paragraph("Total transaksi    : " + lap.ringkasan.jumlah, normal));
            if ("Pemasukan".equals(jenis)) {
                doc.add(new Paragraph("Total pemasukan    : " + rp.format(lap.ringkasan.pemasukan), tebal));
            } else {
                doc.add(new Paragraph("Total pengeluaran  : " + rp.format(lap.ringkasan.pengeluaran), tebal));
            }
            doc.close();
        } catch (DocumentException e) {
            throw new IOException("Gagal membuat PDF: " + e.getMessage(), e);
        }
    }

    private static PdfPCell sel(String teks, Font f, int align) {
        PdfPCell c = new PdfPCell(new Phrase(teks == null ? "" : teks, f));
        c.setHorizontalAlignment(align);
        c.setPadding(4);
        return c;
    }
}