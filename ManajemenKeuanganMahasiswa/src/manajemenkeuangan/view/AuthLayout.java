package manajemenkeuangan.view;

import java.awt.*;
import java.awt.geom.RoundRectangle2D;
import javax.swing.*;

/** Tata letak bersama halaman masuk dan daftar: ilustrasi di kiri, formulir di kanan. */
final class AuthLayout {
    private AuthLayout() { }

    static JPanel create(String headline, String description, JComponent form) {
        JPanel root = new JPanel(new GridLayout(1, 2));
        root.setBackground(Theme.SURFACE);

        JPanel left = new Art();
        left.setLayout(new BorderLayout());
        left.setBorder(BorderFactory.createEmptyBorder(34, 40, 34, 40));
        left.add(Ui.text("Manajemen Keuangan Mahasiswa", Theme.bold(14), Theme.MINT), BorderLayout.NORTH);
        JPanel words = Ui.column();
        words.add(Ui.text(headline, Theme.heavy(29), Theme.ON_PINE));
        words.add(Ui.gap(10));
        words.add(Ui.text(description, Theme.regular(14), Theme.ON_PINE_MUTED));
        left.add(words, BorderLayout.SOUTH);

        Ui.Page right = new Ui.Page(new GridBagLayout());
        right.setBorder(BorderFactory.createEmptyBorder());
        GridBagConstraints c = new GridBagConstraints();
        c.fill = GridBagConstraints.HORIZONTAL;
        c.weightx = 1;
        c.insets = new Insets(24, 52, 24, 52);
        right.add(form, c);

        root.add(left);
        root.add(Ui.scroll(right));
        return root;
    }

    /** Ilustrasi dompet, kartu, dan koin yang digambar langsung (tanpa file gambar). */
    private static final class Art extends JPanel {
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.smooth(g);
            int w = getWidth(), h = getHeight();
            g2.setPaint(new GradientPaint(0, 0, Theme.PINE_LIGHT, w, h, Theme.PINE));
            g2.fillRect(0, 0, w, h);

            double s = Math.min(1.0, Math.min(w / 420.0, (h - 190) / 250.0));
            g2.translate(w / 2.0 - 140 * s, 70 + Math.max(0, (h - 260 - 230 * s) / 2));
            g2.scale(s, s);

            // kartu di belakang dompet
            Graphics2D card = (Graphics2D) g2.create();
            card.rotate(Math.toRadians(-9), 130, 70);
            card.setColor(Theme.MINT);
            card.fill(new RoundRectangle2D.Double(40, 18, 185, 112, 18, 18));
            card.setColor(Theme.PINE);
            card.fillRoundRect(58, 40, 30, 22, 7, 7);
            card.dispose();

            // dompet
            g2.setColor(new Color(0, 0, 0, 45));
            g2.fillRoundRect(36, 90, 224, 144, 30, 30);
            g2.setColor(new Color(0xF4FBF9));
            g2.fillRoundRect(28, 80, 224, 144, 30, 30);
            g2.setColor(new Color(0xC9E5DE));
            g2.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND, 1f,
                    new float[]{6f, 7f}, 0f));
            g2.drawRoundRect(40, 92, 200, 120, 22, 22);
            g2.setColor(Theme.PINE_LIGHT);
            g2.fillRoundRect(178, 126, 88, 52, 22, 22);
            g2.setColor(Theme.MINT);
            g2.fillOval(195, 143, 18, 18);

            coin(g2, 244, 26, 50);
            coin(g2, 0, 196, 40);
            coin(g2, 276, 206, 30);
            g2.dispose();
        }

        private void coin(Graphics2D g2, int x, int y, int d) {
            g2.setColor(new Color(0xF2B94B));
            g2.fillOval(x, y, d, d);
            g2.setColor(new Color(0xFCE0A0));
            g2.setStroke(new BasicStroke(2.4f));
            g2.drawOval(x + 6, y + 6, d - 12, d - 12);
            g2.setColor(new Color(0x9A6510));
            g2.setFont(Theme.heavy(d * 0.3f));
            FontMetrics fm = g2.getFontMetrics();
            g2.drawString("Rp", x + (d - fm.stringWidth("Rp")) / 2, y + (d + fm.getAscent()) / 2 - 2);
        }
    }
}
