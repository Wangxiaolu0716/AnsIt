package ltd.tgwgroup.ansit;

import java.util.ArrayList;
import java.util.List;

/**
 * TAP lines emitted by the model for objective questions:
 * {@code TAP <question> <choice> <x> <y>} where x and y are ratios of the whole screenshot.
 */
final class TapPlan {
    static final int MAX_TAPS = 20;
    record Tap(int number, String choice, float x, float y) { }

    static List<Tap> parse(String answer) {
        List<Tap> taps = new ArrayList<>();
        if (answer == null) return taps;
        for (String raw : answer.split("\\R")) {
            String line = raw.trim();
            if (!isTapLine(line)) continue;
            String[] parts = line.split("\\s+");
            if (parts.length != 5) continue;
            try {
                int number = Integer.parseInt(parts[1]);
                String choice = parts[2];
                if (choice.isEmpty() || choice.length() > 4) continue;
                float x = Float.parseFloat(parts[3].replace(',', '.'));
                float y = Float.parseFloat(parts[4].replace(',', '.'));
                if (!Float.isFinite(x) || !Float.isFinite(y)) continue;
                if (x >= 0f && x <= 1f && y >= 0f && y <= 1f) {
                    // Already ratios of the screenshot.
                } else if (x > 1f && y > 1f && x <= 100f && y <= 100f) { x /= 100f; y /= 100f; }
                else continue;
                taps.add(new Tap(number, choice, x, y));
                if (taps.size() >= MAX_TAPS) break;
            } catch (NumberFormatException invalid) { }
        }
        return taps;
    }

    static boolean isTapLine(String line) {
        return line != null && line.length() > 4 && line.regionMatches(true, 0, "TAP ", 0, 4);
    }

    /** Removes machine-readable TAP lines so only the readable answer is shown or stored. */
    static String strip(String answer) {
        if (answer == null) return "";
        StringBuilder out = new StringBuilder();
        for (String line : answer.split("\\R", -1)) {
            if (isTapLine(line.trim())) continue;
            out.append(line).append('\n');
        }
        return out.toString().trim();
    }
    private TapPlan() { }
}
