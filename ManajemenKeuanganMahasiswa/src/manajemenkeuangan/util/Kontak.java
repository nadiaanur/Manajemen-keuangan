package manajemenkeuangan.util;

import java.util.Locale;
import java.util.regex.Pattern;

/** Validasi dan penyeragaman email serta nomor HP. */
public final class Kontak {
    private static final Pattern EMAIL = Pattern.compile("^[^@\\s]+@[^@\\s]+\\.[^@\\s]{2,}$");

    private Kontak() { }

    /** Huruf kecil tanpa spasi; null bila kosong. */
    public static String email(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String v = input.trim().toLowerCase(Locale.ROOT);
        if (!EMAIL.matcher(v).matches()) throw new IllegalArgumentException("Format email tidak valid.");
        return v;
    }

    /** 0812..., +62812..., 62812..., dan 812... diseragamkan menjadi 62812...; null bila kosong. */
    public static String nomorHp(String input) {
        if (input == null || input.trim().isEmpty()) return null;
        String v = input.replaceAll("[\\s\\-().]", "");
        if (v.startsWith("+")) v = v.substring(1);
        if (v.startsWith("0")) v = "62" + v.substring(1);
        else if (v.startsWith("8")) v = "62" + v;
        if (!v.matches("628\\d{7,12}"))
            throw new IllegalArgumentException("Nomor HP tidak valid. Contoh: 081234567890.");
        return v;
    }

    /** Username tidak boleh menyerupai email atau nomor HP agar login tidak tertukar. */
    public static void cekUsername(String username) {
        String v = username.trim();
        if (v.contains("@") || v.matches("\\+?[\\d\\s\\-]{9,}"))
            throw new IllegalArgumentException("Username tidak boleh berupa email atau nomor HP.");
    }
}
