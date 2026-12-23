package dev.vanta.gui;

public final class Theme {
    public static final int BACKDROP = 0x99020806;
    public static final int PANEL_TOP = 0xF4101A16, PANEL_BOTTOM = 0xF8080D0B;
    public static final int SIDEBAR = 0x66040807;
    public static final int CARD = 0xFF121A17, CARD_HOVER = 0xFF17241F;
    public static final int BORDER = 0x1FA7F3D0, LINE = 0x14D1FAE5;
    public static final int EMERALD = 0xFF10B981, BRIGHT = 0xFF34D399, MINT = 0xFFA7F3D0, DEEP = 0xFF065F46;
    public static final int TEXT = 0xFFECFDF5, MUTED = 0xFF7F978C, TRACK = 0xFF26332E;

    public static int mix(int a, int b, float t) {
        int out = 0;
        for (int s = 0; s < 32; s += 8) {
            int x = a >>> s & 255, y = b >>> s & 255;
            out |= Math.round(x + (y - x) * Math.max(0, Math.min(1, t))) << s;
        }
        return out;
    }
    public static int alpha(int c, float a) {
        return (c & 0xFFFFFF) | Math.round((c >>> 24) * Math.max(0, Math.min(1, a))) << 24;
    }
}
