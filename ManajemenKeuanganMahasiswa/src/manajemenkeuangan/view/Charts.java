package manajemenkeuangan.view;

import java.awt.*;
import java.awt.geom.*;
import javax.swing.*;

/** Grafik donat dan batang; nilainya berasal dari agregasi SQLite. */
final class Charts {
    private Charts() { }

    private static void centered(Graphics2D g2, String s, int x, int y) {
        g2.drawString(s, x - g2.getFontMetrics().stringWidth(s) / 2, y);
    }

    static final class Donut extends JPanel {
        private double a, b;
        Donut() { setOpaque(false); setPreferredSize(new Dimension(280, 250)); }
        void setValues(double konsumtif, double nonkonsumtif) {
            a = Math.max(0, konsumtif);
            b = Math.max(0, nonkonsumtif);
            repaint();
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.smooth(g);
            int w = getWidth(), h = getHeight();
            double total = a + b;
            int size = Math.max(60, Math.min(Math.min(200, w - 20), h - 64));
            int x = (w - size) / 2, y = 6;
            float thick = Math.max(12, size * 0.13f);
            double d = size - thick;
            g2.setStroke(new BasicStroke(thick, BasicStroke.CAP_BUTT, BasicStroke.JOIN_ROUND));
            g2.setColor(Theme.LINE);
            g2.draw(new Ellipse2D.Double(x + thick / 2, y + thick / 2, d, d));
            if (total > 0) {
                double arc = 360 * a / total;
                g2.setColor(new Color(0xE9A23B));
                g2.draw(new Arc2D.Double(x + thick / 2, y + thick / 2, d, d, 90, -arc, Arc2D.OPEN));
                g2.setColor(new Color(0x17937F));
                g2.draw(new Arc2D.Double(x + thick / 2, y + thick / 2, d, d, 90 - arc, -(360 - arc), Arc2D.OPEN));
            }
            int cx = w / 2, cy = y + size / 2;
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.regular(11.5f));
            centered(g2, total > 0 ? "Total" : "Belum ada", cx, cy - 5);
            g2.setColor(Theme.INK);
            g2.setFont(Theme.bold(total > 0 ? Math.max(11, size / 13f) : 11.5f));
            centered(g2, total > 0 ? Theme.rupiah(total) : "pengeluaran", cx, cy + 13);
            legend(g2, y + size + 24, new Color(0xE9A23B), "Konsumtif", a, total);
            legend(g2, y + size + 46, new Color(0x17937F), "Nonkonsumtif", b, total);
            g2.dispose();
        }
        private void legend(Graphics2D g2, int y, Color color, String name, double v, double total) {
            g2.setColor(color);
            g2.fillOval(6, y - 9, 10, 10);
            g2.setColor(Theme.INK);
            g2.setFont(Theme.regular(12));
            g2.drawString(name + (total > 0 ? " " + Math.round(v * 100 / total) + "%" : ""), 23, y);
            g2.setFont(Theme.semi(12));
            String s = Theme.rupiah(v);
            g2.drawString(s, getWidth() - 6 - g2.getFontMetrics().stringWidth(s), y);
        }
    }

    static final class Bars extends JPanel {
        private double in, out;
        Bars() { setOpaque(false); setPreferredSize(new Dimension(280, 250)); }
        void setValues(double pemasukan, double pengeluaran) {
            in = Math.max(0, pemasukan);
            out = Math.max(0, pengeluaran);
            repaint();
        }
        @Override protected void paintComponent(Graphics g) {
            Graphics2D g2 = Ui.smooth(g);
            int w = getWidth(), top = 28, base = getHeight() - 30;
            int height = Math.max(40, base - top);
            g2.setColor(Theme.LINE);
            for (int i = 0; i <= 4; i++) g2.drawLine(6, base - i * height / 4, w - 6, base - i * height / 4);
            double max = Math.max(1, Math.max(in, out));
            bar(g2, w / 4 + 6, base, (int) (height * in / max), in, "Pemasukan", new Color(0x17937F));
            bar(g2, 3 * w / 4 - 6, base, (int) (height * out / max), out, "Pengeluaran", new Color(0xE5606A));
            g2.dispose();
        }
        private void bar(Graphics2D g2, int cx, int base, int h, double v, String name, Color color) {
            int bw = Math.min(76, Math.max(36, getWidth() / 5));
            if (h > 0) {
                Graphics2D clip = (Graphics2D) g2.create();
                clip.clipRect(cx - bw / 2, base - h, bw, h);
                clip.setColor(color);
                clip.fillRoundRect(cx - bw / 2, base - h, bw, h + 14, 14, 14);
                clip.dispose();
            }
            g2.setColor(Theme.INK);
            g2.setFont(Theme.bold(12));
            centered(g2, Theme.rupiah(v), cx, base - h - 9);
            g2.setColor(Theme.MUTED);
            g2.setFont(Theme.regular(12));
            centered(g2, name, cx, base + 20);
        }
    }
}
