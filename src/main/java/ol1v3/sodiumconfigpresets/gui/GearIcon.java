package ol1v3.sodiumconfigpresets.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * The gear on the heading. Eight teeth do not fit the ten GUI pixels the icon has, so it is worked out for the real
 * pixels of the screen (ten times the GUI scale) with soft edges, and drawn at that size.
 */
public final class GearIcon {
    /** The icon's width and height in GUI pixels. */
    public static final int SIZE = 10;

    /** A row of screen pixels with one opacity: x1 to x2 (exclusive) in row y, alpha 1 to 255. */
    public record Run(int x1, int x2, int y, int alpha) {}

    private static final int TEETH = 8;
    private static final double OUTER = 0.5, BODY = 0.35, HOLE = 0.2, TOOTH_BASE = 0.24, TOOTH_TIP = 0.15;
    private static final int SAMPLES = 4;
    private static final Map<Integer, List<Run>> CACHE = new HashMap<>();

    private GearIcon() {}

    /** The gear for this GUI scale, as runs of screen pixels from its top left corner. */
    public static List<Run> runs(int guiScale) {
        return CACHE.computeIfAbsent(Math.max(1, Math.min(guiScale, 16)), GearIcon::build);
    }

    private static List<Run> build(int guiScale) {
        int n = SIZE * guiScale;
        List<Run> runs = new ArrayList<>();
        for (int y = 0; y < n; y++) {
            int start = 0, alpha = 0;
            for (int x = 0; x <= n; x++) {
                // 16 steps of opacity, so that neighbours with the same one share a run
                int a = x == n ? -1 : (int) Math.round(coverage(x, y, n) * 15) * 17;
                if (a == alpha) continue;
                if (alpha > 0) runs.add(new Run(start, x, y, alpha));
                start = x;
                alpha = a;
            }
        }
        return List.copyOf(runs);
    }

    /** How much of this pixel the gear covers, 0 to 1. */
    static double coverage(int x, int y, int n) {
        int inside = 0;
        for (int sy = 0; sy < SAMPLES; sy++) {
            for (int sx = 0; sx < SAMPLES; sx++) {
                double px = (x + (sx + 0.5) / SAMPLES) / n - 0.5;
                double py = (y + (sy + 0.5) / SAMPLES) / n - 0.5;
                if (inGear(px, py)) inside++;
            }
        }
        return inside / (double) (SAMPLES * SAMPLES);
    }

    private static boolean inGear(double px, double py) {
        double r = Math.hypot(px, py);
        if (r < HOLE || r > OUTER) return false;
        if (r <= BODY) return true;
        for (int tooth = 0; tooth < TEETH; tooth++) {
            double angle = 2 * Math.PI * tooth / TEETH;
            double along = Math.cos(angle) * px + Math.sin(angle) * py;
            if (along <= 0) continue;
            double across = Math.abs(-Math.sin(angle) * px + Math.cos(angle) * py);
            double f = Math.max(0, Math.min(1, (along - BODY) / (OUTER - BODY)));
            if (across <= (TOOTH_BASE + (TOOTH_TIP - TOOTH_BASE) * f) / 2) return true;
        }
        return false;
    }
}
