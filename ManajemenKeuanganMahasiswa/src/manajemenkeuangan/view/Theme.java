package manajemenkeuangan.view;

import java.awt.Color;
import java.awt.Font;
import java.awt.GraphicsEnvironment;
import java.io.InputStream;
import java.text.NumberFormat;
import java.util.Locale;
import javax.swing.UIManager;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;

/** Warna, huruf, dan pengaturan tampilan global. Mendukung tema terang dan gelap. */
public final class Theme {

    public static boolean dark = false;

    public static Color PAGE, SURFACE, SOFT, LINE, INK, MUTED, PRIMARY, PRIMARY_SOFT,
            INCOME, INCOME_SOFT, EXPENSE, EXPENSE_SOFT, AMBER, AMBER_SOFT;
    /** Warna sidebar dan kartu saldo, sama di kedua tema. */
    public static final Color PINE = new Color(12, 56, 53);
    public static final Color PINE_LIGHT = new Color(16, 107, 96);
    public static final Color MINT = new Color(111, 224, 196);
    public static final Color ON_PINE = new Color(240, 250, 247);
    public static final Color ON_PINE_MUTED = new Color(166, 204, 196);

    private static final String[] WEIGHTS = {"Regular", "Medium", "SemiBold", "Bold", "ExtraBold"};
    private static final Font[] FONTS = new Font[WEIGHTS.length];

    static {
        for (int i = 0; i < WEIGHTS.length; i++) {
            try (InputStream in = Theme.class.getResourceAsStream("fonts/PlusJakartaSans-" + WEIGHTS[i] + ".ttf")) {
                FONTS[i] = Font.createFont(Font.TRUETYPE_FONT, in);
                GraphicsEnvironment.getLocalGraphicsEnvironment().registerFont(FONTS[i]);
            } catch (Exception e) {
                FONTS[i] = new Font("Segoe UI", i < 2 ? Font.PLAIN : Font.BOLD, 12);
            }
        }
        palette();
    }

    private Theme() {
    }

    public static Font regular(float size) { return FONTS[0].deriveFont(size); }
    public static Font medium(float size) { return FONTS[1].deriveFont(size); }
    public static Font semi(float size) { return FONTS[2].deriveFont(size); }
    public static Font bold(float size) { return FONTS[3].deriveFont(size); }
    public static Font heavy(float size) { return FONTS[4].deriveFont(size); }

    public static String rupiah(double value) {
        NumberFormat f = NumberFormat.getCurrencyInstance(new Locale("id", "ID"));
        f.setMinimumFractionDigits(0);
        f.setMaximumFractionDigits(value == Math.rint(value) ? 0 : 2);
        return f.format(value);
    }

    private static Color c(int light, int night) {
        return new Color(dark ? night : light);
    }

    private static void palette() {
        PAGE = c(0xF2F6F5, 0x0F1716);
        SURFACE = c(0xFFFFFF, 0x18221F);
        SOFT = c(0xF6F9F8, 0x1F2B28);
        LINE = c(0xDFE8E6, 0x2C3B37);
        INK = c(0x142B29, 0xE8F1EF);
        MUTED = c(0x5F7573, 0x95ABA6);
        PRIMARY = c(0x0E766A, 0x2FA891);
        PRIMARY_SOFT = c(0xDFF3EE, 0x1D3A34);
        INCOME = c(0x0F8A68, 0x4FD1A5);
        INCOME_SOFT = c(0xE1F5EC, 0x1B3A2F);
        EXPENSE = c(0xC93F52, 0xFF8791);
        EXPENSE_SOFT = c(0xFDE9EB, 0x3D252A);
        AMBER = c(0xB56D0A, 0xF2B454);
        AMBER_SOFT = c(0xFDF0D9, 0x3B2F1C);
    }

    /** Menerapkan palet ke komponen standar Swing (dialog, pemilih file, dan sebagainya). */
    public static void applyTheme() {
        palette();
        try {
            UIManager.setLookAndFeel(UIManager.getCrossPlatformLookAndFeelClassName());
        } catch (Exception ignored) {
            // tetap memakai tampilan bawaan
        }
        for (String k : new String[]{"Label", "TextField", "PasswordField", "ComboBox", "List", "Table",
                "OptionPane.message", "ToolTip", "FileChooser"}) {
            UIManager.put(k + (k.contains(".") ? "Font" : ".font"), new FontUIResource(regular(13)));
        }
        UIManager.put("Button.font", new FontUIResource(semi(13)));
        UIManager.put("OptionPane.buttonFont", new FontUIResource(semi(13)));
        for (String k : new String[]{"Panel", "OptionPane", "Viewport", "FileChooser", "Button", "ToggleButton",
                "ScrollPane"}) {
            UIManager.put(k + ".background", new ColorUIResource(SURFACE));
        }
        for (String k : new String[]{"Label", "Button", "ToggleButton", "TextField", "PasswordField",
                "ComboBox", "List", "Table", "ToolTip"}) {
            UIManager.put(k + ".foreground", new ColorUIResource(INK));
        }
        for (String k : new String[]{"TextField", "PasswordField", "ComboBox", "List", "Table", "ToolTip"}) {
            UIManager.put(k + ".background", new ColorUIResource(SURFACE));
        }
        UIManager.put("OptionPane.messageForeground", new ColorUIResource(INK));
        UIManager.put("TextField.caretForeground", new ColorUIResource(PRIMARY));
        UIManager.put("Button.gradient", null);
        UIManager.put("Button.select", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("Button.focus", new ColorUIResource(PRIMARY));
        UIManager.put("ComboBox.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("ComboBox.selectionForeground", new ColorUIResource(INK));
        UIManager.put("List.selectionBackground", new ColorUIResource(PRIMARY_SOFT));
        UIManager.put("List.selectionForeground", new ColorUIResource(INK));
    }
}
