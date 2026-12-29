package com.cabinet.rdv.notification;

public final class PhoneNumbers {
    private PhoneNumbers() {}

    /** Convertit un numéro saisi à la main en format international (E.164), ou renvoie null s'il est inutilisable. */
    public static String toE164(String raw, String defaultCountryCode) {
        if (raw == null) {
            return null;
        }
        String s = raw.replaceAll("[\\s.\\-()]", "");
        if (s.isEmpty()) {
            return null;
        }
        if (s.startsWith("+")) {
            return validate(s);
        }
        if (s.startsWith("00")) {
            return validate("+" + s.substring(2));
        }
        return validate(defaultCountryCode + s.replaceFirst("^0+", ""));
    }

    private static String validate(String s) {
        return s.matches("\\+\\d{8,15}") ? s : null;
    }
}
