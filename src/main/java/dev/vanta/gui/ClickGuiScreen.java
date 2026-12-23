package dev.vanta.gui;

import dev.vanta.VantaClient;
import dev.vanta.module.*;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.*;

public final class ClickGuiScreen extends Screen {
    private static final float W = 460, H = 290, TOP = 42, SIDE = 116, ITEM = 33;
    private static Category selected = Category.COMBAT; // remembered between openings

    private final Map<Category, List<ModuleCard>> cards = new EnumMap<>(Category.class);
    private final float[] hover = new float[6], active = new float[6];
    private float progress, page, scroll, scrollTarget, highlightY = -1;
    private float offX, offY, grabX, grabY;
    private boolean closing, dragging;
    private long last = System.nanoTime();
    // layout of the last frame, used to map the mouse
    private float baseK = 1, k = 1, originX, originY;

    public ClickGuiScreen() {
        super(Text.literal("Vanta Client"));
        for (Category c : Category.values())
            cards.put(c, ModuleRegistry.in(c).stream().map(ModuleCard::new).toList());
    }

    private float mousePxX() {
        return (float) (client.mouse.getX() * client.getWindow().getFramebufferWidth() / client.getWindow().getWidth());
    }
    private float mousePxY() {
        return (float) (client.mouse.getY() * client.getWindow().getFramebufferHeight() / client.getWindow().getHeight());
    }
    private float mx() { return (mousePxX() - originX) / k; }
    private float my() { return (mousePxY() - originY) / k; }

    @Override
    public void renderBackground(DrawContext ctx, int mouseX, int mouseY, float delta) {
        float a = Anim.stage(progress, 0, 0.5f);
        if (a > 0.5f) applyBlur(ctx); // blur strength follows the Accessibility setting
        ctx.fill(0, 0, width, height, Theme.alpha(Theme.BACKDROP, a));
    }

    @Override
    public void render(DrawContext ctx, int mouseX, int mouseY, float delta) {
        long now = System.nanoTime();
        float dt = Math.min(0.05f, (now - last) / 1e9f);
        last = now;
        progress = Math.max(0, Math.min(1, progress + dt / (closing ? -0.22f : 0.55f)));
        if (closing && progress <= 0) { client.setScreen(null); return; }

        int fw = client.getWindow().getFramebufferWidth(), fh = client.getWindow().getFramebufferHeight();
        // half steps keep text crisp at every resolution
        baseK = Math.max(1, (float) Math.floor(Math.min(fw / 700f, fh / 400f) * 2) / 2);
        baseK = Math.min(baseK, Math.min(fw / (W + 8), fh / (H + 8)));
        float in = Anim.stage(progress, 0, 0.6f);
        k = baseK * (0.9f + 0.1f * in);

        if (dragging) { offX = mousePxX() - grabX; offY = mousePxY() - grabY; }
        float limX = Math.max(0, (fw - W * baseK) / 2), limY = Math.max(0, (fh - H * baseK) / 2);
        offX = Math.max(-limX, Math.min(limX, offX));
        offY = Math.max(-limY, Math.min(limY, offY));
        originX = Math.round(fw / 2f + offX - W * k / 2);
        originY = Math.round(fh / 2f + offY - H * k / 2 + (1 - in) * 14 * baseK);

        float gui = (float) client.getWindow().getScaleFactor();
        ctx.getMatrices().pushMatrix();
        ctx.getMatrices().scale(1 / gui, 1 / gui);
        ctx.getMatrices().translate(originX, originY);
        ctx.getMatrices().scale(k, k);
        Draw d = new Draw(ctx, textRenderer, k, baseK);
        float mx = mx(), my = my();

        d.alpha = in;
        d.shadow(0, 0, W, H, 12);
        d.rect(0, 0, W, H, 12, Theme.PANEL_TOP, Theme.PANEL_BOTTOM);
        d.outline(0, 0, W, H, 12, Theme.BORDER);
        header(d, now);
        sidebar(d, mx, my, dt);
        content(d, mx, my, dt);

        // one-time light sweep across the top edge while opening
        float sweep = Anim.stage(progress, 0.2f, 1);
        if (!closing && sweep < 1) {
            d.alpha = (float) Math.sin(sweep * Math.PI);
            float sx = 14 + sweep * (W - 118);
            for (int i = 0; i < 18; i++)
                d.rect(sx + i * 5, 0, 5, 1.2f, 0, Theme.alpha(Theme.MINT, 1 - Math.abs(i - 8.5f) / 9));
        }
        ctx.getMatrices().popMatrix();
    }

    private void header(Draw d, long now) {
        float t = Anim.stage(progress, 0.15f, 0.65f);
        d.alpha = t;
        Icons.logo(d, 17, 14, Anim.stage(progress, 0.2f, 0.85f));
        float slide = (1 - t) * -8;
        d.text("Vanta", 39 + slide, 21.5f, Theme.TEXT, 1.35f);
        d.text("client " + VantaClient.VERSION, 45 + slide + d.width("Vanta", 1.35f), 23, Theme.MUTED, 0.75f);

        String status = ModuleRegistry.enabledCount() + " enabled";
        float sw = d.width(status, 0.8f) + 28, sx = W - sw - 14;
        float pulse = (float) (0.5 + 0.5 * Math.sin(now / 4e8));
        d.rect(sx, 13, sw, 17, 8.5f, Theme.alpha(Theme.EMERALD, 0.10f));
        d.outline(sx, 13, sw, 17, 8.5f, Theme.BORDER);
        d.rect(sx + 7, 18, 7, 7, 3.5f, Theme.alpha(Theme.BRIGHT, 0.15f + 0.25f * pulse));
        d.rect(sx + 9, 20, 3, 3, 1.5f, Theme.BRIGHT);
        d.text(status, sx + 19, 21.5f, Theme.MINT, 0.8f);
        d.rect(1, TOP, (W - 2) * t, 0.6f, 0, Theme.LINE);
    }

    private void sidebar(Draw d, float mx, float my, float dt) {
        d.alpha = Anim.stage(progress, 0.2f, 0.6f);
        d.rect(6, TOP + 6, SIDE - 12, H - TOP - 12, 8, Theme.SIDEBAR);
        float target = TOP + 12 + selected.ordinal() * ITEM;
        highlightY = highlightY < 0 ? target : Anim.approach(highlightY, target, 16, dt);
        d.rect(11, highlightY, SIDE - 22, 28, 7, Theme.alpha(Theme.EMERALD, 0.24f), Theme.alpha(Theme.DEEP, 0.30f));
        d.outline(11, highlightY, SIDE - 22, 28, 7, Theme.alpha(Theme.BRIGHT, 0.28f));
        d.rect(8, highlightY + 7, 2, 14, 1, Theme.BRIGHT);

        for (Category c : Category.values()) {
            int i = c.ordinal();
            float y = TOP + 12 + i * ITEM;
            boolean over = mx >= 11 && mx < SIDE - 11 && my >= y && my < y + 28;
            hover[i] = Anim.approach(hover[i], over ? 1 : 0, 14, dt);
            active[i] = Anim.approach(active[i], c == selected ? 1 : 0, 12, dt);
            float t = Anim.stage(progress, 0.25f + i * 0.06f, 0.65f + i * 0.06f);
            d.alpha = t;
            float x = 19 + (1 - t) * -16 + hover[i] * 2;
            if (c != selected) d.rect(11, y, SIDE - 22, 28, 7, Theme.alpha(Theme.MINT, hover[i] * 0.06f));
            int col = Theme.mix(Theme.mix(Theme.MUTED, Theme.TEXT, hover[i]), Theme.MINT, active[i]);
            Icons.draw(d, c, x, y + 8, 12, col);
            d.text(c.label, x + 21, y + 14, col, 0.95f);
        }
    }

    private void content(Draw d, float mx, float my, float dt) {
        float t = Anim.stage(progress, 0.35f, 0.95f);
        page = Anim.approach(page, 1, 11, dt);
        float x = SIDE + 6, w = W - x - 14, top = TOP + 36, bottom = H - 10;
        float rise = (1 - t) * 14 + (1 - page) * 10;
        d.alpha = t * page;
        d.text(selected.label, x + 2, TOP + 19 + rise, Theme.TEXT, 1.3f);
        List<ModuleCard> list = cards.get(selected);

        float total = 0;
        for (ModuleCard c : list) total += c.height() + 7;
        float max = Math.max(0, total - 7 - (bottom - top));
        scrollTarget = Math.max(0, Math.min(max, scrollTarget));
        scroll = Anim.approach(scroll, scrollTarget, 15, dt);

        d.ctx.enableScissor((int) x - 2, (int) top, (int) (x + w + 8), (int) bottom);
        if (list.isEmpty()) {
            float cy = top + 70 + rise;
            Icons.draw(d, selected, x + w / 2 - 14, cy - 36, 28, Theme.alpha(Theme.EMERALD, 0.55f));
            String a = "No " + selected.label.toLowerCase() + " modules yet";
            String b = "Modules you register will appear here";
            d.text(a, x + (w - d.width(a, 1)) / 2, cy + 8, Theme.TEXT, 1);
            d.text(b, x + (w - d.width(b, 0.8f)) / 2, cy + 22, Theme.MUTED, 0.8f);
        }
        boolean inside = my >= top && my < bottom;
        float y = top - scroll + rise;
        for (ModuleCard c : list) {
            c.render(d, x, y, w, mx, inside ? my : -999, dt);
            y += c.height() + 7;
        }
        d.ctx.disableScissor();
        if (max > 0) {
            float view = bottom - top, thumb = Math.max(20, view * view / (view + max));
            d.rect(W - 9, top + (view - thumb) * Math.min(1, scroll / max), 2.5f, thumb, 1.25f, Theme.alpha(Theme.EMERALD, 0.6f));
        }
    }

    private void select(Category c) {
        if (c == selected) return;
        selected = c;
        page = scroll = scrollTarget = 0;
    }

    @Override
    public boolean mouseClicked(Click click, boolean doubled) {
        if (closing) return true;
        float mx = mx(), my = my();
        if (mx >= 0 && mx < W && my >= 0 && my < TOP && click.button() == 0) {
            dragging = true;
            grabX = mousePxX() - offX;
            grabY = mousePxY() - offY;
        } else if (mx >= 11 && mx < SIDE - 11 && click.button() == 0) {
            for (Category c : Category.values()) {
                float y = TOP + 12 + c.ordinal() * ITEM;
                if (my >= y && my < y + 28) select(c);
            }
        } else if (my >= TOP + 36 && my < H - 10) {
            for (ModuleCard c : cards.get(selected)) if (c.click(mx, my, click.button())) break;
        }
        return true;
    }

    @Override
    public boolean mouseReleased(Click click) {
        dragging = false;
        cards.get(selected).forEach(ModuleCard::release);
        return true;
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        scrollTarget -= (float) vertical * 30;
        return true;
    }

    @Override
    public boolean keyPressed(KeyInput input) {
        if (VantaClient.openKey.matchesKey(input)) closing = !closing; // pressing again mid-close reopens
        else if (input.isEscape()) close();
        return true;
    }

    @Override
    public void close() { closing = true; dragging = false; }

    @Override
    public boolean shouldPause() { return false; }
}
