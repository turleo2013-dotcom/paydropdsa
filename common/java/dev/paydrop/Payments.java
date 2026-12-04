package dev.paydrop;

import java.util.regex.*;

/** Pure chat parsing, no Minecraft imports. */
public final class Payments {
    public record Payment(String name, double amount) {}

    // Anchored to the start of the line, so normal player chat ("Bob: X paid you $1B") cannot fake it.
    public static final String DEFAULT_REGEX =
        "^\\.?([A-Za-z0-9_]{2,17}) paid you \\$ ?([0-9][0-9,]*(?:\\.[0-9]+)?) ?([KkMmBbTt])?\\.?$";

    public static Payment parse(Pattern p, String line) {
        Matcher m = p.matcher(line.replaceAll("§.", "").trim());
        if (!m.find()) return null;
        double v = Double.parseDouble(m.group(2).replace(",", ""));
        String s = m.group(3);
        if (s != null) v *= switch (s.toUpperCase()) { case "K" -> 1e3; case "M" -> 1e6; case "B" -> 1e9; default -> 1e12; };
        return new Payment(m.group(1), v);
    }

    public static String money(double v) {
        String[] u = {"", "K", "M", "B", "T"};
        int i = 0;
        while (v >= 999.995 && i < 4) { v /= 1000; i++; }
        String n = String.format(java.util.Locale.ROOT, "%.2f", v).replaceAll("\\.?0+$", "");
        return "$" + n + u[i];
    }

    public static int tier(double v) {
        return v >= 1e8 ? 3 : v >= 1e7 ? 2 : v >= 1e6 ? 1 : 0;
    }
}
