package util;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;

public class SecurityUtil {
    private static final String SALT = "examease_salt_2026";

    public static String hashPassword(String rawPassword) {
        try {
            MessageDigest md = MessageDigest.getInstance("SHA-256");
            byte[] digest = md.digest((SALT + ":" + rawPassword).getBytes(StandardCharsets.UTF_8));
            StringBuilder hex = new StringBuilder("sha256$");
            for (byte b : digest) {
                hex.append(String.format("%02x", b));
            }
            return hex.toString();
        } catch (Exception e) {
            throw new RuntimeException("Unable to hash password", e);
        }
    }

    public static boolean verifyPassword(String rawPassword, String storedHash) {
        if (rawPassword == null || storedHash == null) return false;
        if ("DEMO_ONLY".equals(storedHash)) {
            return "Demo@1234".equals(rawPassword);
        }
        return hashPassword(rawPassword).equals(storedHash);
    }

    public static String validatePassword(String pw) {
        if (pw == null || pw.isEmpty()) return "Password is required.";
        if (pw.length() < 8) return "Password must be at least 8 characters.";
        if (!pw.matches(".*[A-Za-z].*") || !pw.matches(".*\\d.*")) {
            return "Password must include at least one letter and one number.";
        }
        return null;
    }
}
