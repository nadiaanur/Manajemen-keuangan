package manajemenkeuangan.view;

import java.awt.*;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import javax.swing.*;
import manajemenkeuangan.service.GoogleAuthService;

/** Menjalankan login Google di latar belakang dengan dialog tunggu yang bisa dibatalkan. */
final class GoogleLogin {
    private GoogleLogin() { }

    static void jalankan(JFrame owner, Consumer<GoogleAuthService.Profil> selesai) {
        GoogleAuthService google;
        try {
            google = GoogleAuthService.dariKonfigurasi();
        } catch (IllegalStateException ex) {
            JOptionPane.showMessageDialog(owner, ex.getMessage(), "Login Google", JOptionPane.WARNING_MESSAGE);
            return;
        }
        if (google == null) {
            JOptionPane.showMessageDialog(owner, "Login Google belum diatur.\n\n"
                    + "Isi client_id dan client_secret di file\n"
                    + GoogleAuthService.FILE_KONFIGURASI.toAbsolutePath() + "\n\n"
                    + "Langkah membuatnya ada di docs/LOGIN_GOOGLE.md.",
                    "Login Google", JOptionPane.INFORMATION_MESSAGE);
            return;
        }

        JDialog tunggu = new JDialog(owner, "Login Google", true);
        JPanel p = Ui.column();
        p.setOpaque(true);
        p.setBackground(Theme.SURFACE);
        p.setBorder(BorderFactory.createEmptyBorder(22, 24, 18, 24));
        p.add(Ui.text("Lanjutkan di browser", Theme.bold(17), Theme.INK));
        p.add(Ui.gap(8));
        p.add(Ui.text("Pilih akun Google-mu, lalu kembali ke sini.", Theme.regular(13), Theme.MUTED));
        p.add(Ui.gap(18));
        JButton batal = Ui.button("Batal", Ui.Kind.OUTLINE);
        p.add(Ui.row(0, batal));
        tunggu.setContentPane(p);
        tunggu.pack();
        tunggu.setLocationRelativeTo(owner);
        tunggu.setDefaultCloseOperation(JDialog.DO_NOTHING_ON_CLOSE);
        batal.addActionListener(e -> google.batalkan());
        tunggu.addWindowListener(new java.awt.event.WindowAdapter() {
            @Override public void windowClosing(java.awt.event.WindowEvent e) { google.batalkan(); }
        });

        new SwingWorker<GoogleAuthService.Profil, Void>() {
            @Override protected GoogleAuthService.Profil doInBackground() throws Exception {
                return google.masuk(GoogleAuthService::bukaBrowserSistem);
            }
            @Override protected void done() {
                tunggu.dispose();
                try {
                    selesai.accept(get());
                } catch (ExecutionException ex) {
                    if (ex.getCause() instanceof CancellationException) return;
                    JOptionPane.showMessageDialog(owner, ex.getCause().getMessage(), "Login Google gagal",
                            JOptionPane.WARNING_MESSAGE);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                } catch (RuntimeException ex) {
                    JOptionPane.showMessageDialog(owner, ex.getMessage(), "Login Google gagal",
                            JOptionPane.WARNING_MESSAGE);
                }
            }
        }.execute();
        tunggu.setVisible(true);
    }
}
