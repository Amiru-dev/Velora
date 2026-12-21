package model;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.nio.file.StandardOpenOption;
import java.security.MessageDigest;
import java.security.SecureRandom;
import java.util.Base64;

/**
 * Admin authentication.
 *
 * The password is never hard-coded:
 *  - VELORA_ADMIN_EMAIL / VELORA_ADMIN_PASSWORD environment variables, or
 *  - a generated password stored in ~/.velora/admin-password.txt.
 *
 * The generated file is created on first use and its location is written to
 * the server log so the administrator can retrieve it.
 */
public final class AdminAuth {

    private static volatile String cachedPassword;

    private AdminAuth() {
    }

    public static boolean isValid(String email, String password) {
        if (email == null || password == null) {
            return false;
        }
        byte[] expectedEmail = AppConfig.adminEmail().toLowerCase().getBytes(StandardCharsets.UTF_8);
        byte[] suppliedEmail = email.trim().toLowerCase().getBytes(StandardCharsets.UTF_8);
        byte[] expectedPassword = password().getBytes(StandardCharsets.UTF_8);
        byte[] suppliedPassword = password.getBytes(StandardCharsets.UTF_8);

        boolean emailMatches = MessageDigest.isEqual(expectedEmail, suppliedEmail);
        boolean passwordMatches = MessageDigest.isEqual(expectedPassword, suppliedPassword);
        return emailMatches & passwordMatches;
    }

    private static synchronized String password() {
        if (cachedPassword != null) {
            return cachedPassword;
        }

        String configured = AppConfig.get("VELORA_ADMIN_PASSWORD", null);
        if (configured != null) {
            cachedPassword = configured;
            return cachedPassword;
        }

        Path directory = Paths.get(System.getProperty("user.home"), ".velora");
        Path file = directory.resolve("admin-password.txt");

        try {
            if (Files.exists(file)) {
                String existing = new String(Files.readAllBytes(file), StandardCharsets.UTF_8).trim();
                if (!existing.isEmpty()) {
                    cachedPassword = existing;
                    return cachedPassword;
                }
            }

            Files.createDirectories(directory);
            byte[] random = new byte[18];
            new SecureRandom().nextBytes(random);
            cachedPassword = Base64.getUrlEncoder().withoutPadding().encodeToString(random);
            Files.write(file, cachedPassword.getBytes(StandardCharsets.UTF_8),
                    StandardOpenOption.CREATE, StandardOpenOption.TRUNCATE_EXISTING);

            System.out.println("================================================================");
            System.out.println("Velora admin account: " + AppConfig.adminEmail());
            System.out.println("A new admin password was generated and saved to:");
            System.out.println("  " + file.toAbsolutePath());
            System.out.println("Set VELORA_ADMIN_EMAIL / VELORA_ADMIN_PASSWORD to override it.");
            System.out.println("================================================================");
            return cachedPassword;
        } catch (IOException e) {
            throw new IllegalStateException("Unable to provision the admin password", e);
        }
    }
}
