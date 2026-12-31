package manajemenkeuangan.service;

import com.sun.net.httpserver.HttpServer;
import java.awt.Desktop;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.io.Reader;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.net.URI;
import java.net.URLDecoder;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.time.Duration;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * Login Google memakai OAuth 2.0 untuk aplikasi desktop: browser sistem, alamat
 * balik 127.0.0.1, dan PKCE. Client ID dibaca dari data/google.properties.
 */
public class GoogleAuthService {
    public static final Path FILE_KONFIGURASI = Paths.get("data", "google.properties");

    /** Identitas yang dikembalikan Google. */
    public static final class Profil {
        public final String sub;
        public final String email;
        public final String nama;
        public Profil(String sub, String email, String nama) {
            this.sub = sub;
            this.email = email;
            this.nama = nama;
        }
    }

    /** Dipakai UI untuk membuka browser dan membatalkan penantian. */
    public interface Browser {
        void buka(URI alamat) throws IOException;
    }

    private final String clientId;
    private final String clientSecret;
    private final String authUrl;
    private final String tokenUrl;
    private final CompletableFuture<Map<String, String>> balasan = new CompletableFuture<>();

    public GoogleAuthService(String clientId, String clientSecret, String authUrl, String tokenUrl) {
        this.clientId = clientId;
        this.clientSecret = clientSecret;
        this.authUrl = authUrl;
        this.tokenUrl = tokenUrl;
    }

    /** Membaca konfigurasi; null bila Client ID belum diisi. */
    public static GoogleAuthService dariKonfigurasi() {
        if (!Files.isRegularFile(FILE_KONFIGURASI)) return null;
        Properties p = new Properties();
        try (Reader r = new InputStreamReader(Files.newInputStream(FILE_KONFIGURASI), StandardCharsets.UTF_8)) {
            p.load(r);
        } catch (IOException e) {
            throw new IllegalStateException("Gagal membaca " + FILE_KONFIGURASI + ": " + e.getMessage(), e);
        }
        String id = p.getProperty("client_id", "").trim();
        if (id.isEmpty()) return null;
        return new GoogleAuthService(id, p.getProperty("client_secret", "").trim(),
                "https://accounts.google.com/o/oauth2/v2/auth", "https://oauth2.googleapis.com/token");
    }

    public static void bukaBrowserSistem(URI alamat) throws IOException {
        if (!Desktop.isDesktopSupported() || !Desktop.getDesktop().isSupported(Desktop.Action.BROWSE))
            throw new IOException("Browser tidak dapat dibuka otomatis di komputer ini.");
        Desktop.getDesktop().browse(alamat);
    }

    public void batalkan() {
        balasan.cancel(true);
    }

    /** Memblokir sampai pengguna selesai di browser (maksimal 3 menit). Panggil di luar EDT. */
    public Profil masuk(Browser browser) throws IOException, InterruptedException {
        String state = acak();
        String verifier = acak();
        HttpServer server = HttpServer.create(new InetSocketAddress(InetAddress.getByName("127.0.0.1"), 0), 0);
        server.createContext("/", x -> {
            Map<String, String> q = query(x.getRequestURI().getRawQuery());
            // abaikan permintaan lain (mis. favicon) dan balasan dengan state yang tidak cocok
            boolean sah = state.equals(q.get("state"));
            byte[] html = ("<!doctype html><meta charset=utf-8><body style='font-family:sans-serif;padding:48px'><h2>"
                    + (sah && q.containsKey("code") ? "Berhasil. Silakan kembali ke aplikasi."
                    : "Login tidak selesai. Kembali ke aplikasi untuk mencoba lagi.")
                    + "</h2></body>").getBytes(StandardCharsets.UTF_8);
            x.getResponseHeaders().set("Content-Type", "text/html; charset=utf-8");
            x.sendResponseHeaders(sah ? 200 : 400, html.length);
            try (OutputStream o = x.getResponseBody()) {
                o.write(html);
            }
            if (sah) balasan.complete(q);
        });
        server.start();
        try {
            String redirect = "http://127.0.0.1:" + server.getAddress().getPort();
            browser.buka(URI.create(authUrl + "?" + form(
                    "client_id", clientId, "redirect_uri", redirect, "response_type", "code",
                    "scope", "openid email profile", "state", state, "prompt", "select_account",
                    "code_challenge", challenge(verifier), "code_challenge_method", "S256")));
            Map<String, String> q;
            try {
                q = balasan.get(3, TimeUnit.MINUTES);
            } catch (TimeoutException e) {
                throw new IOException("Waktu login habis. Coba lagi.");
            } catch (ExecutionException e) {
                throw new IOException("Login Google gagal.", e);
            }
            if (!q.containsKey("code")) throw new IOException("Login Google dibatalkan.");
            return tukar(q.get("code"), verifier, redirect);
        } finally {
            server.stop(0);
        }
    }

    private Profil tukar(String code, String verifier, String redirect) throws IOException, InterruptedException {
        String isi = form("client_id", clientId, "code", code, "code_verifier", verifier,
                "redirect_uri", redirect, "grant_type", "authorization_code");
        if (!clientSecret.isEmpty()) isi += "&" + form("client_secret", clientSecret);
        HttpResponse<String> r = HttpClient.newBuilder().connectTimeout(Duration.ofSeconds(15)).build().send(
                HttpRequest.newBuilder(URI.create(tokenUrl)).timeout(Duration.ofSeconds(30))
                        .header("Content-Type", "application/x-www-form-urlencoded")
                        .POST(HttpRequest.BodyPublishers.ofString(isi)).build(),
                HttpResponse.BodyHandlers.ofString());
        String token = teks(r.body(), "id_token");
        if (r.statusCode() != 200 || token == null)
            throw new IOException("Google menolak login (" + r.statusCode() + "). Periksa client_id dan client_secret.");
        return bacaIdToken(token);
    }

    /**
     * Token diterima langsung dari server Google lewat HTTPS, sehingga cukup memeriksa
     * penerbit, tujuan, masa berlaku, dan status verifikasi email.
     */
    private Profil bacaIdToken(String token) throws IOException {
        String[] bagian = token.split("\\.");
        if (bagian.length != 3) throw new IOException("Balasan Google tidak dikenali.");
        String json = new String(Base64.getUrlDecoder().decode(bagian[1]), StandardCharsets.UTF_8);
        String iss = teks(json, "iss");
        Matcher exp = Pattern.compile("\"exp\"\\s*:\\s*(\\d+)").matcher(json);
        boolean sah = clientId.equals(teks(json, "aud"))
                && ("https://accounts.google.com".equals(iss) || "accounts.google.com".equals(iss))
                && exp.find() && Long.parseLong(exp.group(1)) > System.currentTimeMillis() / 1000
                && Pattern.compile("\"email_verified\"\\s*:\\s*\"?true").matcher(json).find();
        String sub = teks(json, "sub"), email = teks(json, "email"), nama = teks(json, "name");
        if (!sah || sub == null || email == null) throw new IOException("Identitas Google tidak dapat diverifikasi.");
        return new Profil(sub, email, nama == null ? email : nama);
    }

    /** Mengambil nilai teks dari JSON datar, termasuk escape unicode. */
    static String teks(String json, String kunci) {
        Matcher m = Pattern.compile("\"" + kunci + "\"\\s*:\\s*\"((?:\\\\.|[^\"\\\\])*)\"").matcher(json);
        if (!m.find()) return null;
        String s = m.group(1);
        StringBuilder out = new StringBuilder();
        for (int i = 0; i < s.length(); i++) {
            char c = s.charAt(i);
            if (c == '\\' && i + 1 < s.length()) {
                c = s.charAt(++i);
                if (c == 'u' && i + 4 < s.length()) {
                    c = (char) Integer.parseInt(s.substring(i + 1, i + 5), 16);
                    i += 4;
                }
            }
            out.append(c);
        }
        return out.toString();
    }

    private static String acak() {
        byte[] b = new byte[48];
        new SecureRandom().nextBytes(b);
        return Base64.getUrlEncoder().withoutPadding().encodeToString(b);
    }

    private static String challenge(String verifier) {
        try {
            return Base64.getUrlEncoder().withoutPadding().encodeToString(MessageDigest.getInstance("SHA-256")
                    .digest(verifier.getBytes(StandardCharsets.US_ASCII)));
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException(e);
        }
    }

    private static String form(String... pasangan) {
        StringBuilder s = new StringBuilder();
        for (int i = 0; i < pasangan.length; i += 2) {
            if (s.length() > 0) s.append('&');
            s.append(pasangan[i]).append('=').append(URLEncoder.encode(pasangan[i + 1], StandardCharsets.UTF_8));
        }
        return s.toString();
    }

    private static Map<String, String> query(String raw) {
        Map<String, String> m = new HashMap<>();
        if (raw == null) return m;
        for (String p : raw.split("&")) {
            int i = p.indexOf('=');
            if (i > 0) m.put(p.substring(0, i), URLDecoder.decode(p.substring(i + 1), StandardCharsets.UTF_8));
        }
        return m;
    }
}
