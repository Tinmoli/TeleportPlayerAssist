package tpa.update;

import java.util.ArrayList;
import java.util.List;
import java.util.Locale;

/**
 * Compares the loose version strings used by Minecraft mod hosting sites.
 *
 * <p>Supported shapes: {@code 1.0.7}, {@code v1.0.7}, {@code 1.1.0-beta.2}, {@code 2.0.0+26.3}.
 * Missing trailing components count as zero, and a prerelease suffix always sorts below the
 * matching release.
 */
public final class VersionComparator {
    private VersionComparator() {}

    /** Returns a negative number, zero, or a positive number when {@code left} is older, equal, or newer. */
    public static int compare(String left, String right) {
        Parsed a = parse(left);
        Parsed b = parse(right);
        int length = Math.max(a.numbers.size(), b.numbers.size());
        for (int i = 0; i < length; i++) {
            int x = i < a.numbers.size() ? a.numbers.get(i) : 0;
            int y = i < b.numbers.size() ? b.numbers.get(i) : 0;
            if (x != y) return Integer.compare(x, y);
        }
        if (a.prerelease == null && b.prerelease == null) return 0;
        if (a.prerelease == null) return 1;
        if (b.prerelease == null) return -1;
        return comparePrerelease(a.prerelease, b.prerelease);
    }

    /**
     * Orders two prerelease suffixes the way a reader would: dot separated identifiers compared
     * one by one, numeric identifiers numerically, so {@code beta.2} sorts below {@code beta.10}.
     */
    private static int comparePrerelease(String left, String right) {
        String[] a = left.split("\\.");
        String[] b = right.split("\\.");
        int length = Math.max(a.length, b.length);
        for (int i = 0; i < length; i++) {
            if (i >= a.length) return -1;
            if (i >= b.length) return 1;
            Integer x = numeric(a[i]);
            Integer y = numeric(b[i]);
            int result;
            if (x != null && y != null) {
                result = Integer.compare(x, y);
            } else if (x != null) {
                result = -1;
            } else if (y != null) {
                result = 1;
            } else {
                result = a[i].compareTo(b[i]);
            }
            if (result != 0) return result;
        }
        return 0;
    }

    private static Integer numeric(String identifier) {
        if (identifier.isEmpty() || identifier.length() > 9) return null;
        for (int i = 0; i < identifier.length(); i++) {
            if (!Character.isDigit(identifier.charAt(i))) return null;
        }
        return Integer.valueOf(identifier);
    }

    /** Reports whether the version carries a prerelease suffix such as {@code -beta.1}. */
    public static boolean hasPrerelease(String version) {
        return parse(version).prerelease != null;
    }

    private static Parsed parse(String raw) {
        Parsed parsed = new Parsed();
        if (raw == null) return parsed;
        String value = raw.trim().toLowerCase(Locale.ROOT);
        while (!value.isEmpty() && (value.charAt(0) == 'v' || value.charAt(0) == ' ')) {
            value = value.substring(1);
        }
        int dash = value.indexOf('-');
        if (dash >= 0) {
            parsed.prerelease = value.substring(dash + 1);
            value = value.substring(0, dash);
        } else {
            int plus = value.indexOf('+');
            if (plus >= 0) value = value.substring(0, plus);
        }
        StringBuilder digits = new StringBuilder();
        for (int i = 0; i < value.length(); i++) {
            char character = value.charAt(i);
            if (Character.isDigit(character)) {
                digits.append(character);
            } else if (digits.length() > 0) {
                parsed.numbers.add(toNumber(digits));
                digits.setLength(0);
            }
        }
        if (digits.length() > 0) parsed.numbers.add(toNumber(digits));
        return parsed;
    }

    private static int toNumber(CharSequence digits) {
        if (digits.length() > 9) return Integer.MAX_VALUE;
        return Integer.parseInt(digits.toString());
    }

    private static final class Parsed {
        private final List<Integer> numbers = new ArrayList<>();
        private String prerelease;
    }
}
