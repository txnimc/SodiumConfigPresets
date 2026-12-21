package ol1v3.sodiumconfigpresets.preset;

import java.util.Locale;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * A rough sort of graphics cards into low-end, mid-range and high-end, from the name and vendor the driver reports
 * (nothing is measured). Built-in graphics, software renderers, phones' and handhelds' chips are low-end; desktop cards
 * go by their generation and class; laptop cards rank a step lower than the desktop card of the same name, except the
 * top ones. A name it does not know is mid-range. No Minecraft classes here, so it is unit tested.
 */
public enum GpuTier {
    LOW("low"), MID("mid"), HIGH("high");

    private final String key;

    GpuTier(String key) {
        this.key = key;
    }

    /** The name in preset files: low, mid or high. */
    public String key() {
        return key;
    }

    public static GpuTier byKey(String key) {
        if (key == null) return null;
        for (GpuTier tier : values()) if (tier.key.equalsIgnoreCase(key.trim())) return tier;
        return null;
    }

    private static final Pattern NVIDIA = Pattern.compile("\\b(rtx|gtx|gts)\\s*(\\d{3,4})\\s*(ti|super)?");
    private static final Pattern NVIDIA_WORKSTATION = Pattern.compile("\\brtx\\s*a(\\d{3,4})");
    private static final Pattern RADEON_RX = Pattern.compile("\\brx\\s*(\\d{3,4})\\s*(xtx|xt|gre)?\\s*([ms])?\\b");
    private static final Pattern ARC = Pattern.compile("\\barc(?:\\(tm\\))?\\s*([ab])(\\d{3})(m)?\\b");
    private static final Pattern APPLE = Pattern.compile("\\bapple m(\\d+)(\\s*(pro|max|ultra))?");

    /**
     * @param renderer   the renderer string (OpenGL's GL_RENDERER, or the device name)
     * @param vendor     the vendor string, may be empty
     * @param integrated true when the graphics API says the device is built into the processor
     */
    public static GpuTier of(String renderer, String vendor, boolean integrated) {
        String r = renderer == null ? "" : renderer.toLowerCase(Locale.ROOT);
        String v = vendor == null ? "" : vendor.toLowerCase(Locale.ROOT);
        String all = r + " " + v;
        if (r.isBlank()) return MID;

        if (has(all, "llvmpipe", "softpipe", "lavapipe", "swiftshader", "microsoft basic", "gdi generic", "virgl", "svga3d",
            "vmware", "parallels", "virtualbox", "zink")) return LOW;
        Matcher apple = APPLE.matcher(r);
        if (apple.find()) {
            String kind = apple.group(3);
            if ("max".equals(kind) || "ultra".equals(kind)) return HIGH;
            if ("pro".equals(kind)) return MID;
            return Integer.parseInt(apple.group(1)) >= 3 ? MID : LOW;
        }
        if (has(all, "apple", "adreno", "mali", "powervr", "videocore", "tegra", "qualcomm")) return LOW;

        if (has(all, "nvidia", "geforce", "quadro", "titan") || NVIDIA.matcher(r).find()) return nvidia(r);
        if (has(all, "intel")) return intel(r);
        if (has(all, "amd", "ati ", "radeon", "advanced micro devices")) return amd(r);
        return integrated ? LOW : MID;
    }

    private static GpuTier nvidia(String r) {
        boolean laptop = has(r, "laptop", "max-q", "mobile") || Pattern.compile("\\d{3,4}m\\b").matcher(r).find();
        if (r.contains("titan")) return has(r, "titan rtx", "titan v") ? HIGH : MID;
        if (Pattern.compile("\\bmx\\s?\\d{3}").matcher(r).find() || Pattern.compile("\\bgt\\s?\\d").matcher(r).find()) return LOW;
        Matcher ws = NVIDIA_WORKSTATION.matcher(r);
        if (ws.find()) return Integer.parseInt(ws.group(1)) >= 4000 ? HIGH : MID;
        Matcher m = NVIDIA.matcher(r);
        if (!m.find()) return r.contains("quadro") ? LOW : MID;
        int n = Integer.parseInt(m.group(2));
        boolean ti = "ti".equals(m.group(3)), sup = "super".equals(m.group(3));
        if (n < 1000) return LOW; // GTX 9xx and older
        int gen = n / 100, cls = n % 100;
        GpuTier desktop;
        if (cls == 0) desktop = n >= 4000 ? HIGH : MID; // workstation cards: RTX 2000, 4000 Ada...
        else if (gen == 10) desktop = cls <= 50 ? LOW : MID;
        else if (gen == 16) desktop = cls <= 50 && !sup ? LOW : MID;
        else if (gen == 20) desktop = cls >= 80 && ti ? HIGH : MID;
        else if (gen == 30) desktop = cls >= 70 ? HIGH : MID;
        else if (gen == 40) desktop = cls >= 70 || (cls == 60 && ti) ? HIGH : MID;
        else if (gen >= 50) desktop = cls >= 60 ? HIGH : MID;
        else desktop = MID;
        return laptop ? laptop(desktop, cls >= 80, cls <= 50) : desktop;
    }

    private static GpuTier intel(String r) {
        Matcher m = ARC.matcher(r);
        if (!m.find()) return LOW; // UHD, Iris Xe, Arc built into the processor
        int model = Integer.parseInt(m.group(2));
        boolean laptop = m.group(3) != null;
        GpuTier desktop = m.group(1).equals("a") && model < 500 ? LOW : MID;
        return laptop ? laptop(desktop, false, model < 700) : desktop;
    }

    private static GpuTier amd(String r) {
        if (has(r, "custom gpu", "vangogh", "van gogh")) return LOW; // Steam Deck
        if (has(r, "vega 56", "vega 64", "radeon vii")) return MID;
        Matcher m = RADEON_RX.matcher(r);
        if (!m.find()) return LOW; // "Radeon Graphics", "Radeon 780M", Vega 8 and other built-in graphics, old HD and R9 cards
        int n = Integer.parseInt(m.group(1));
        String suffix = m.group(2);
        boolean laptop = m.group(3) != null;
        if (n < 1000) return n % 100 >= 70 && n >= 470 ? MID : LOW; // RX 470 to 590
        int gen = n / 1000, model = n % 1000;
        int cls = model >= 100 ? model / 100 : model / 10; // 6700 -> 7, 9070 -> 7
        GpuTier desktop;
        if (gen == 5) desktop = cls <= 4 ? LOW : MID;
        else if (gen == 6) desktop = cls <= 5 ? LOW : cls <= 7 ? MID : HIGH;
        else if (gen == 7) desktop = cls <= 5 ? LOW : cls == 6 ? MID : HIGH;
        else if (gen >= 9) desktop = cls >= 7 || (cls == 6 && suffix != null) ? HIGH : MID;
        else desktop = MID;
        return laptop ? laptop(desktop, false, cls <= 5) : desktop;
    }

    /** A laptop card: the top class keeps its rank, the rest drop to mid-range, the smallest to low-end. */
    private static GpuTier laptop(GpuTier desktop, boolean top, boolean small) {
        if (desktop == HIGH) return top ? HIGH : MID;
        if (desktop == MID) return small ? LOW : MID;
        return LOW;
    }

    private static boolean has(String text, String... words) {
        for (String w : words) if (text.contains(w)) return true;
        return false;
    }
}
