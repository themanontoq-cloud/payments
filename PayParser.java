package de.payeffects;

import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** Liest Betrag und Spielername aus der Server-Nachricht. */
public final class PayParser {
    public record Payment(String name, double amount) {}

    private static final String NAME = "(?:\\[[^\\]]{1,20}\\] ?)?(?<name>\\.?[A-Za-z0-9_]{1,16})";
    private static final String AMOUNT = "\\$? ?(?<amount>\\d[\\d.,]*(?:[KkMmBbTt](?![A-Za-z]))?) ?[$€]?";

    // ^ am Anfang: Chatnachrichten wie "<Bob> Max paid you 100B" zaehlen nicht.
    public static final List<String> DEFAULT_PATTERNS = List.of(
        "^" + NAME + " (?:has )?(?:paid|sent) you " + AMOUNT,
        "^You (?:have )?received " + AMOUNT + " from " + NAME,
        "^" + AMOUNT + " has been received from " + NAME,
        "^Du hast " + AMOUNT + " von " + NAME + " (?:erhalten|bekommen)",
        "^" + NAME + " hat dir " + AMOUNT + " (?:gezahlt|bezahlt|gegeben|gesendet|überwiesen|geschickt)"
    );

    public static Payment parse(String message, List<String> patterns) {
        String clean = message.replaceAll("§.", "").trim();
        for (String regex : patterns) {
            try {
                Matcher m = Pattern.compile(regex).matcher(clean);
                if (m.find()) {
                    double amount = parseAmount(m.group("amount"));
                    if (amount > 0) return new Payment(m.group("name"), amount);
                }
            } catch (IllegalArgumentException ignored) {
                // kaputtes Muster in der Config: ueberspringen
            }
        }
        return null;
    }

    /** "1B", "1.5b", "100,000,000", "100.000.000" */
    public static double parseAmount(String text) {
        String s = text.trim().toUpperCase().replaceAll("[.,]+$", "");
        if (s.isEmpty()) return -1;
        double factor = 1;
        int i = "KMBT".indexOf(s.charAt(s.length() - 1));
        if (i >= 0) {
            factor = Math.pow(1000, i + 1);
            s = s.substring(0, s.length() - 1);
        }
        if (s.matches("\\d{1,3}([.,]\\d{3})+([.,]\\d{1,2})?") && factor == 1) {
            String decimals = "";
            if (s.matches(".*[.,]\\d{1,2}")) {
                int cut = Math.max(s.lastIndexOf('.'), s.lastIndexOf(','));
                decimals = "." + s.substring(cut + 1);
                s = s.substring(0, cut);
            }
            s = s.replaceAll("[.,]", "") + decimals;
        } else {
            s = s.replace(',', '.');
        }
        try {
            return Double.parseDouble(s) * factor;
        } catch (NumberFormatException e) {
            return -1;
        }
    }

    public static String format(double a) {
        String[] units = {"T", "B", "M", "K"};
        double[] values = {1e12, 1e9, 1e6, 1e3};
        for (int i = 0; i < units.length; i++) {
            if (a >= values[i]) {
                return String.valueOf(Math.round(a / values[i] * 10) / 10.0).replaceAll("\\.0$", "") + units[i];
            }
        }
        return String.valueOf(Math.round(a));
    }
}
