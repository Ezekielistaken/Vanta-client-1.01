package dev.vanta.gui;

import dev.vanta.module.Module;
import dev.vanta.module.Setting;

public final class ModuleCard {
    private static final float HEAD = 36, ROW = 19;
    public final Module module;
    private float hover, on, open;
    private boolean expanded;
    private Setting.Slider sliding;
    private float x, y, w;

    public ModuleCard(Module module) {
        this.module = module;
        on = module.isEnabled() ? 1 : 0;
    }

    public float height() { return HEAD + open * (module.settings.size() * ROW + 6); }

    public void render(Draw d, float x, float y, float w, float mx, float my, float dt) {
        this.x = x; this.y = y; this.w = w;
        boolean over = mx >= x && mx < x + w && my >= y && my < y + height();
        hover = Anim.approach(hover, over ? 1 : 0, 14, dt);
        on = Anim.approach(on, module.isEnabled() ? 1 : 0, 14, dt);
        open = Anim.approach(open, expanded ? 1 : 0, 13, dt);
        float h = height();

        d.rect(x, y, w, h, 7, Theme.mix(Theme.CARD, Theme.CARD_HOVER, hover));
        d.outline(x, y, w, h, 7, Theme.mix(Theme.BORDER, Theme.alpha(Theme.BRIGHT, 0.45f), Math.max(hover * 0.6f, on * 0.7f)));
        d.rect(x + 1, y + HEAD / 2 - 8 * on, 2, 16 * on, 1, Theme.BRIGHT);
        d.text(module.name, x + 12 + hover * 2, y + 13, Theme.mix(Theme.TEXT, Theme.MINT, on), 1);
        d.text(module.description, x + 12 + hover * 2, y + 25, Theme.MUTED, 0.75f);
        d.toggle(x + w - 32, y + 12, on);
        if (!module.settings.isEmpty()) {
            float cx = x + w - 45, cy = y + 18, flip = 1 - 2 * open;
            d.line(cx - 3, cy - 1.5f * flip, cx, cy + 1.5f * flip, 1.1f, Theme.MUTED);
            d.line(cx, cy + 1.5f * flip, cx + 3, cy - 1.5f * flip, 1.1f, Theme.MUTED);
        }
        if (open <= 0) return;

        d.ctx.enableScissor((int) x, (int) (y + HEAD), (int) Math.ceil(x + w), (int) (y + h));
        d.rect(x + 12, y + HEAD, w - 24, 0.6f, 0, Theme.LINE);
        float ry = y + HEAD + 3 + ROW / 2;
        for (Setting s : module.settings) {
            d.text(s.name, x + 12, ry, Theme.MUTED, 0.85f);
            if (s instanceof Setting.Toggle t) {
                d.toggle(x + w - 32, ry - 6, t.value ? 1 : 0);
            } else if (s instanceof Setting.Slider sl) {
                float tx = x + w - 112, tw = 100;
                if (sliding == sl) sl.value = sl.min + (sl.max - sl.min) * Math.max(0, Math.min(1, (mx - tx) / tw));
                float f = (float) ((sl.value - sl.min) / (sl.max - sl.min));
                d.rect(tx, ry - 1.5f, tw, 3, 1.5f, Theme.TRACK);
                d.rect(tx, ry - 1.5f, tw * f, 3, 1.5f, Theme.DEEP, Theme.EMERALD);
                d.rect(tx + tw * f - 3.5f, ry - 3.5f, 7, 7, 3.5f, Theme.MINT);
                String v = String.format("%.2f", sl.value);
                d.text(v, tx - 8 - d.width(v, 0.8f), ry, Theme.TEXT, 0.8f);
            } else if (s instanceof Setting.Mode m) {
                float bw = d.width(m.value(), 0.85f) + 14;
                d.rect(x + w - 12 - bw, ry - 7, bw, 14, 4, Theme.alpha(Theme.EMERALD, 0.18f));
                d.text(m.value(), x + w - 5 - bw, ry, Theme.MINT, 0.85f);
            }
            ry += ROW;
        }
        d.ctx.disableScissor();
    }

    public boolean click(float mx, float my, int button) {
        if (mx < x || mx >= x + w || my < y || my >= y + height()) return false;
        if (my < y + HEAD) {
            boolean chevron = mx >= x + w - 52 && mx < x + w - 38;
            if (!module.settings.isEmpty() && (button == 1 || button == 0 && chevron)) expanded = !expanded;
            else if (button == 0) module.toggle();
        } else if (expanded && button == 0) {
            int i = (int) ((my - y - HEAD - 3) / ROW);
            if (i >= 0 && i < module.settings.size()) {
                Setting s = module.settings.get(i);
                if (s instanceof Setting.Toggle t) t.value = !t.value;
                else if (s instanceof Setting.Mode m) m.index = (m.index + 1) % m.options.length;
                else if (s instanceof Setting.Slider sl && mx >= x + w - 116) sliding = sl;
            }
        }
        return true;
    }

    public void release() { sliding = null; }
}
