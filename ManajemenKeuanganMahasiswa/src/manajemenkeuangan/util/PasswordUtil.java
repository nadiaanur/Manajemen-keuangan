package manajemenkeuangan.util;

import java.security.GeneralSecurityException;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

/**
 * Hash password dengan PBKDF2 + salt acak.
 * Format tersimpan: iterasi:salt:hash (salt dan hash dalam Base64).
 */
public final class PasswordUtil {
    private static final int ITERASI = 120_000;
    private static final int PANJANG_BIT = 256;

    private PasswordUtil() { }

    public static String hash(String password) {
        byte[] salt = new byte[16];
        new SecureRandom().nextBytes(salt);
        Base64.Encoder b64 = Base64.getEncoder();
        return ITERASI + ":" + b64.encodeToString(salt) + ":"
                + b64.encodeToString(pbkdf2(password, salt, ITERASI));
    }

    public static boolean cocok(String password, String tersimpan) {
        if (password == null || tersimpan == null) return false;
        String[] p = tersimpan.split(":");
        if (p.length != 3) return false;
        try {
            byte[] salt = Base64.getDecoder().decode(p[1]);
            byte[] asli = Base64.getDecoder().decode(p[2]);
            // MessageDigest.isEqual membandingkan dalam waktu konstan
            return MessageDigest.isEqual(asli, pbkdf2(password, salt, Integer.parseInt(p[0])));
        } catch (IllegalArgumentException e) {
            return false;
        }
    }

    private static byte[] pbkdf2(String password, byte[] salt, int iterasi) {
        try {
            PBEKeySpec spec = new PBEKeySpec(password.toCharArray(), salt, iterasi, PANJANG_BIT);
            return SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
        } catch (GeneralSecurityException e) {
            throw new IllegalStateException("Gagal membuat hash password.", e);
        }
    }
}
