package com.um.floodwatch.auth;

import java.util.Locale;
import java.util.regex.Pattern;

public final class AccountClassification {
    public enum Category { STUDENT, STAFF, VISITOR, GUEST }

    private static final Pattern EMAIL = Pattern.compile(
        "^[A-Z0-9!#$%&'*+/=?^_{|}~-]+(?:\\.[A-Z0-9!#$%&'*+/=?^_{|}~-]+)*@"
            + "(?:[A-Z0-9](?:[A-Z0-9-]{0,61}[A-Z0-9])?\\.)+[A-Z]{2,63}$",
        Pattern.CASE_INSENSITIVE);

    private AccountClassification() {}

    public static String normalizeEmail(String email) {
        if (email == null) throw new IllegalArgumentException("Enter a valid email address.");
        String value = email.trim();
        int at = value.lastIndexOf('@');
        if (at <= 0 || at == value.length() - 1) throw new IllegalArgumentException("Enter a valid email address.");
        return value.substring(0, at) + "@" + value.substring(at + 1).toLowerCase(Locale.ROOT);
    }

    public static boolean isValidEmail(String email) {
        try {
            String normalized = normalizeEmail(email);
            return normalized.length() <= 254 && EMAIL.matcher(normalized).matches();
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    public static Category classify(String email) {
        if (!isValidEmail(email)) throw new IllegalArgumentException("Enter a valid email address.");
        String normalized = normalizeEmail(email);
        String domain = normalized.substring(normalized.lastIndexOf('@') + 1).toLowerCase(Locale.ROOT);
        if ("siswa.um.edu.my".equals(domain)) return Category.STUDENT;
        if ("um.edu.my".equals(domain)) return Category.STAFF;
        return Category.VISITOR;
    }

    public static Category classify(boolean anonymous, String email) {
        return anonymous ? Category.GUEST : classify(email);
    }

    public static boolean hasVerifiedUmIdentity(String email, boolean emailVerified, boolean anonymous) {
        if (!emailVerified || anonymous) return false;
        Category category;
        try {
            category = classify(email);
        } catch (IllegalArgumentException invalid) {
            return false;
        }
        return category == Category.STUDENT || category == Category.STAFF;
    }

    public static boolean hasVerifiedEmail(boolean emailVerified, boolean anonymous) {
        return emailVerified && !anonymous;
    }
}