package dev.vanta.gui;

import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.text.Style;
import net.minecraft.text.StyleSpriteSource;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;

/** Anti-aliased primitives. Coordinates are design units; shapes rasterise at real screen pixels. */
public final class Draw {
    public final DrawContext ctx;
    private final TextRenderer font;
    private final float k;
    private final Style style;
    public float alpha = 1;

    public Draw(DrawContext ctx, TextRenderer font, float k, float baseK) {
        this.ctx = ctx; this.font = font; this.k = k;
        int n = Math.max(2, Math.min(12, Math.round(baseK * 2)));
        this.style = Style.EMPTY.withFont(new StyleSpriteSource.Font(Identifier.of("vanta", "ui" + n)));
    }

    private void px(int x1, int y1, int x2, int y2, int color) {
        if (x2 > x1 && y2 > y1 && (color >>> 24) > 0) ctx.fill(x1, y1, x2, y2, color);
    }
    private void begin() { ctx.getMatrices().pushMatrix(); ctx.getMatrices().scale(1 / k, 1 / k); }
    private void end() { ctx.getMatrices().popMatrix(); }

    public void rect(float x, float y, float w, float h, float r, int color) { rect(x, y, w, h, r, color, color); }

    public void rect(float x, float y, float w, float h, float r, int top, int bottom) {
        int x1 = Math.round(x * k), y1 = Math.round(y * k), x2 = Math.round((x + w) * k), y2 = Math.round((y + h) * k);
        if (x2 <= x1 || y2 <= y1) return;
        int rad = Math.min(Math.round(r * k), Math.min(x2 - x1, y2 - y1) / 2);
        int a = Theme.alpha(top, alpha), b = Theme.alpha(bottom, alpha);
        begin();
        for (int i = 0; i < rad; i++) {
            float dy = rad - i - 0.5f;
            float inset = rad - (float) Math.sqrt(rad * rad - dy * dy);
            int full = (int) Math.ceil(inset);
            for (int side = 0; side < 2; side++) {
                int row = side == 0 ? y1 + i : y2 - 1 - i;
                int c = Theme.mix(a, b, (row - y1) / (float) (y2 - y1));
                px(x1 + full, row, x2 - full, row + 1, c);
                int edge = Theme.alpha(c, full - inset);
                if (full > 0) {
                    px(x1 + full - 1, row, x1 + full, row + 1, edge);
                    px(x2 - full, row, x2 - full + 1, row + 1, edge);
                }
            }
        }
        if (y2 - y1 > rad * 2) {
            float span = y2 - y1;
            ctx.fillGradient(x1, y1 + rad, x2, y2 - rad, Theme.mix(a, b, rad / span), Theme.mix(a, b, 1 - rad / span));
        }
        end();
    }

    public void outline(float x, float y, float w, float h, float r, int color) {
        int x1 = Math.round(x * k), y1 = Math.round(y * k), x2 = Math.round((x + w) * k), y2 = Math.round((y + h) * k);
        int rad = Math.min(Math.round(r * k), Math.min(x2 - x1, y2 - y1) / 2);
        int t = Math.max(1, Math.round(k / 2)), c = Theme.alpha(color, alpha);
        begin();
        px(x1 + rad, y1, x2 - rad, y1 + t, c);
        px(x1 + rad, y2 - t, x2 - rad, y2, c);
        px(x1, y1 + rad, x1 + t, y2 - rad, c);
        px(x2 - t, y1 + rad, x2, y2 - rad, c);
        for (int i = 0; i < rad; i++) {
            for (int j = 0; j < rad; j++) {
                float d = (float) Math.hypot(rad - j - 0.5f, rad - i - 0.5f);
                float cover = Math.min(1, rad - d + 0.5f) - Math.max(0, Math.min(1, rad - t - d + 0.5f));
                if (cover <= 0.02f) continue;
                int cc = Theme.alpha(c, cover);
                px(x1 + j, y1 + i, x1 + j + 1, y1 + i + 1, cc);
                px(x2 - j - 1, y1 + i, x2 - j, y1 + i + 1, cc);
                px(x1 + j, y2 - i - 1, x1 + j + 1, y2 - i, cc);
                px(x2 - j - 1, y2 - i - 1, x2 - j, y2 - i, cc);
            }
        }
        end();
    }

    public void shadow(float x, float y, float w, float h, float r) {
        for (int i = 10; i >= 1; i--) rect(x - i * 1.6f, y - i * 1.6f + 4, w + i * 3.2f, h + i * 3.2f, r + i * 1.6f, 0x0E000000);
    }

    public void line(float ax, float ay, float bx, float by, float width, int color) {
        float x1 = ax * k, y1 = ay * k, x2 = bx * k, y2 = by * k, half = width * k / 2;
        float dx = x2 - x1, dy = y2 - y1, len = Math.max(0.0001f, dx * dx + dy * dy);
        int c = Theme.alpha(color, alpha);
        begin();
        for (int y = (int) Math.floor(Math.min(y1, y2) - half - 1); y <= Math.max(y1, y2) + half + 1; y++) {
            for (int x = (int) Math.floor(Math.min(x1, x2) - half - 1); x <= Math.max(x1, x2) + half + 1; x++) {
                float t = Math.max(0, Math.min(1, ((x + 0.5f - x1) * dx + (y + 0.5f - y1) * dy) / len));
                float cover = half + 0.5f - (float) Math.hypot(x + 0.5f - x1 - dx * t, y + 0.5f - y1 - dy * t);
                if (cover > 0.02f) px(x, y, x + 1, y + 1, Theme.alpha(c, Math.min(1, cover)));
            }
        }
        end();
    }

    /** y is the vertical centre of the text. */
    public void text(String s, float x, float y, int color, float scale) {
        int c = Theme.alpha(color, alpha);
        if ((c >>> 24) < 8) return;
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().translate(x, y - 4 * scale);
        ctx.getMatrices().scale(scale, scale);
        ctx.drawText(font, Text.literal(s).setStyle(style), 0, 0, c, false);
        ctx.getMatrices().popMatrix();
    }
    public float width(String s, float scale) { return font.getWidth(Text.literal(s).setStyle(style)) * scale; }

    public void toggle(float x, float y, float on) {
        rect(x - 1.5f, y - 1.5f, 25, 15, 7.5f, Theme.alpha(Theme.EMERALD, on * 0.22f));
        rect(x, y, 22, 12, 6, Theme.mix(Theme.TRACK, Theme.EMERALD, on));
        rect(x + 2 + on * 10, y + 2, 8, 8, 4, Theme.mix(Theme.MUTED, Theme.TEXT, on));
    }
}
