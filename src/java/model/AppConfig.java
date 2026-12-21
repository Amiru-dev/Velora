package model;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;

/**
 * Central configuration.
 *
 * Secrets are resolved in this order:
 *   1. Environment variables (VELORA_DB_PASSWORD, etc.)
 *   2. JVM system properties (-DVELORA_DB_PASSWORD=...)
 *   3. .env file (project root or ~/.velora/.env)
 *
 * The .env file is gitignored and never committed. Create one like:
 *   VELORA_DB_URL=jdbc:mysql://localhost:3306/velora?useSSL=false&allowPublicKeyRetrieval=true
 *   VELORA_DB_USER=root
 *   VELORA_DB_PASSWORD=secret
 *   VELORA_PAYHERE_MERCHANT_ID=1234567
 *   VELORA_PAYHERE_SECRET=your-secret
 *   VELORA_PAYHERE_SANDBOX=true
 *   VELORA_BASE_URL=http://localhost:8080/Velora
 *   VELORA_MAIL_USER=you@gmail.com
 *   VELORA_MAIL_PASSWORD=your-app-password
 *   VELORA_ADMIN_EMAIL=admin@velora.local
 *   VELORA_ADMIN_PASSWORD=your-admin-password
 */
public final class AppConfig {

    private static final ConcurrentMap<String, String> ENV_FILE_CACHE = new ConcurrentHashMap<>();
    private static volatile boolean envFileLoaded = false;

    private AppConfig() {
    }

    private static synchronized void loadEnvFile() {
        if (envFileLoaded) {
            return;
        }
        envFileLoaded = true;

        // Search order:
        //   1. System property velora.env.file (explicit path)
        //   2. Working directory .env
        //   3. Project root .env (two levels up from src/java/model/AppConfig.java is unreliable at runtime,
        //      so also check the user.dir and ../.env)
        //   4. ~/.velora/.env (user home fallback)
        String explicit = System.getProperty("velora.env.file");
        if (explicit == null) {
            explicit = System.getenv("VELORA_ENV_FILE");
        }

        Path[] candidates = new Path[]{
            explicit != null && !explicit.trim().isEmpty() ? Paths.get(explicit.trim()) : null,
            Paths.get(".env"),
            Paths.get("..", ".env"),
            Paths.get(System.getProperty("user.home"), ".velora", ".env")
        };

        for (Path candidate : candidates) {
            if (candidate == null) {
                continue;
            }
            File file = candidate.toFile();
            if (file.exists() && file.isFile()) {
                loadEnvFile(file);
                break;
            }
        }
    }

    private static void loadEnvFile(File file) {
        try (InputStream input = new FileInputStream(file)) {
            Properties props = new Properties();
            // Properties.load uses ISO-8859-1; read as UTF-8 for special chars in passwords
            String content = new String(readAllBytes(input), StandardCharsets.UTF_8);
            for (String line : content.split("\\r?\\n")) {
                String trimmed = line.trim();
                if (trimmed.isEmpty() || trimmed.startsWith("#")) {
                    continue;
                }
                int eq = trimmed.indexOf('=');
                if (eq <= 0) {
                    continue;
                }
                String key = trimmed.substring(0, eq).trim();
                String value = trimmed.substring(eq + 1).trim();
                // Strip surrounding quotes if present
                if (value.length() >= 2
                        && ((value.startsWith("\"") && value.endsWith("\""))
                        || (value.startsWith("'") && value.endsWith("'")))) {
                    value = value.substring(1, value.length() - 1);
                }
                ENV_FILE_CACHE.put(key, value);
            }
        } catch (IOException e) {
            // Silently ignore — env vars/system properties may still provide values
        }
    }

    private static byte[] readAllBytes(InputStream input) throws IOException {
        java.io.ByteArrayOutputStream buffer = new java.io.ByteArrayOutputStream();
        byte[] data = new byte[8192];
        int n;
        while ((n = input.read(data)) != -1) {
            buffer.write(data, 0, n);
        }
        return buffer.toByteArray();
    }

    public static String get(String key, String defaultValue) {
        // 1. Environment variables (highest priority)
        String value = System.getenv(key);
        if (value == null || value.trim().isEmpty()) {
            // 2. JVM system properties
            value = System.getProperty(key);
        }
        if (value == null || value.trim().isEmpty()) {
            // 3. .env file
            loadEnvFile();
            value = ENV_FILE_CACHE.get(key);
        }
        if (value == null || value.trim().isEmpty()) {
            return defaultValue;
        }
        return value.trim();
    }

    /* ------------------------------------------------------------------ */
    /* Database                                                            */
    /* ------------------------------------------------------------------ */

    public static String dbUrl() {
        return get("VELORA_DB_URL",
                "jdbc:mysql://localhost:3306/velora?useSSL=false&allowPublicKeyRetrieval=true");
    }

    public static String dbUser() {
        return get("VELORA_DB_USER", "root");
    }

    public static String dbPassword() {
        return get("VELORA_DB_PASSWORD", "");
    }

    /* ------------------------------------------------------------------ */
    /* PayHere                                                             */
    /* ------------------------------------------------------------------ */

    public static String payhereMerchantId() {
        return get("VELORA_PAYHERE_MERCHANT_ID", "");
    }

    public static String payhereSecret() {
        return get("VELORA_PAYHERE_SECRET", "");
    }

    public static boolean payhereSandbox() {
        return Boolean.parseBoolean(get("VELORA_PAYHERE_SANDBOX", "true"));
    }

    public static String baseUrl() {
        String url = get("VELORA_BASE_URL", "http://localhost:8080/Velora");
        while (url.endsWith("/")) {
            url = url.substring(0, url.length() - 1);
        }
        return url;
    }

    /* ------------------------------------------------------------------ */
    /* Mail                                                                */
    /* ------------------------------------------------------------------ */

    public static String mailUser() {
        return get("VELORA_MAIL_USER", "");
    }

    public static String mailPassword() {
        return get("VELORA_MAIL_PASSWORD", "");
    }

    public static boolean isMailConfigured() {
        return !mailUser().isEmpty() && !mailPassword().isEmpty();
    }

    /* ------------------------------------------------------------------ */
    /* Admin                                                               */
    /* ------------------------------------------------------------------ */

    public static String adminEmail() {
        return get("VELORA_ADMIN_EMAIL", "admin@velora.local");
    }
}
