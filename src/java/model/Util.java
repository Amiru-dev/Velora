package model;

import java.security.SecureRandom;

/**
 *
 * @author amiru
 */
public class Util {

    private static final SecureRandom RANDOM = new SecureRandom();

    public static String generateCode() {
        return String.format("%06d", RANDOM.nextInt(1_000_000));
    }

    public static boolean isEmailValid(String email) {
        if (email == null) {
            return false;
        }
        return email.length() <= 45
                && email.matches("^[a-zA-Z0-9_!#$%&’*+/=?`{|}~^.-]+@[a-zA-Z0-9.-]+$");
    }

    public static boolean isPasswordValid(String password) {
        return password != null
                && password.length() >= 8
                && password.length() <= 100
                && password.matches("^(?=.*[a-z])(?=.*[A-Z])(?=.*\\d)(?=.*[@#$%^&+=!]).{8,}$");
    }

    /** Sri Lankan postal code (five digits). */
    public static boolean isCodeValid(String code) {
        return code != null && code.matches("^\\d{5}$");
    }

    public static boolean isInteger(String value) {
        return value != null && value.matches("^\\d{1,9}$");
    }

    public static boolean isDouble(String text) {
        return text != null && text.matches("^\\d+(\\.\\d{1,2})?$");
    }

    public static boolean isMobileValid(String mobile) {
        return normalizeMobile(mobile) != null;
    }

    /**
     * Accepts +947XXXXXXXX or 07XXXXXXXX and returns the canonical
     * +947XXXXXXXX form, or null when the number is invalid.
     */
    public static String normalizeMobile(String mobile) {
        if (mobile == null) {
            return null;
        }
        String digits = mobile.replaceAll("[\\s-]", "");
        if (digits.matches("^\\+947[01245678]\\d{7}$")) {
            return digits;
        }
        if (digits.matches("^07[01245678]\\d{7}$")) {
            return "+94" + digits.substring(1);
        }
        return null;
    }
}
