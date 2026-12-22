package com.velix.client.menu;

import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.Locale;

/** ClickGUI dạng cột: kéo tiêu đề để di chuyển, chuột phải để thu gọn hoặc mở cài đặt. */
final class ClickGui extends Screen {
    private static final int W = 112, HEAD = 20, ROW = 16, ACCENT = 0xFF8B6CFF;
    private TextFieldWidget search;
    private int drag = -1, scroll;
    private double dx, dy;

    ClickGui() { super(Text.literal("Velix")); }

    private float scale() { return Math.min(1f, Math.min(width / (W * 5 + 40f), height / 300f)); }
    private int px(int i) { return (int) Hud.num("gui.x" + i, 8 + i * (W + 6)); }
    private int py(int i) { return (int) Hud.num("gui.y" + i, 8) - scroll; }
    private boolean folded(int i) { return Hud.num("gui.fold" + i, 0) == 1; }

    private boolean matches(String name) {
        String q = search.getText().toLowerCase(Locale.ROOT);
        return name.toLowerCase(Locale.ROOT).contains(q) || Lang.tr(name).toLowerCase(Locale.ROOT).contains(q);
    }

    @Override protected void init() {
        search = new TextFieldWidget(textRenderer, width / 2 - 75, height - 24, 150, 16, Text.literal("search"));
        addDrawableChild(search);
    }

    @Override public void render(DrawContext g, int mouseX, int mouseY, float dt) {
        g.fill(0, 0, width, height, 0x90000000);
        float k = scale();
        int mx = (int) (mouseX / k), my = (int) (mouseY / k);
        g.getMatrices().pushMatrix();
        g.getMatrices().scale(k, k);
        for (int i = 0; i < InGameMenu.GROUPS.length; i++) {
            int x = px(i), y = py(i), h = HEAD;
            if (!folded(i)) for (String id : InGameMenu.MODS[i]) if (matches(id)) h += ROW;
            SkinScreen.round(g, x, y, W, h + 4, 0xF00E0E12);
            g.fill(x + 6, y + HEAD - 2, x + W - 6, y + HEAD - 1, ACCENT);
            g.drawText(textRenderer, UI.t(InGameMenu.GROUPS[i]), x + 8, y + 6, 0xFFFFFFFF, false);
            if (folded(i)) continue;
            int row = y + HEAD;
            for (String id : InGameMenu.MODS[i]) {
                if (!matches(id)) continue;
                boolean on = InGameMenu.isOn(id), over = mx >= x && mx < x + W && my >= row && my < row + ROW;
                if (on || over) SkinScreen.round(g, x + 3, row, W - 6, ROW - 1, on ? 0x508B6CFF : 0x20FFFFFF);
                g.drawText(textRenderer, UI.t(id), x + 8, row + 4, on ? 0xFFFFFFFF : 0xFF9A9AA6, false);
                row += ROW;
            }
        }
        g.getMatrices().popMatrix();
        super.render(g, mouseX, mouseY, dt);
        String hint = Lang.vi() ? "Chuột phải: cài đặt | O: tùy chọn game | H: chỉnh HUD | L: ngôn ngữ | R: dọn RAM"
                : "Right click: settings | O: game options | H: edit HUD | L: language | R: clean RAM";
        g.drawText(textRenderer, UI.t(hint), (width - textRenderer.getWidth(UI.t(hint))) / 2, height - 36, 0xFF8E8E9A, false);
    }

    @Override public boolean mouseClicked(Click e, boolean dbl) {
        if (super.mouseClicked(e, dbl)) return true;
        setFocused(null);
        double mx = e.x() / scale(), my = e.y() / scale();
        for (int i = InGameMenu.GROUPS.length - 1; i >= 0; i--) {
            int x = px(i), y = py(i);
            if (mx < x || mx >= x + W || my < y) continue;
            if (my < y + HEAD) {
                if (e.button() == 1) { Hud.set("gui.fold" + i, folded(i) ? 0 : 1); Hud.save(); }
                else { drag = i; dx = mx - x; dy = my - y; }
                return true;
            }
            if (folded(i)) continue;
            int row = y + HEAD;
            for (String id : InGameMenu.MODS[i]) {
                if (!matches(id)) continue;
                if (my >= row && my < row + ROW) {
                    if (e.button() == 1) client.setScreen(new SettingsScreen(this, i, id));
                    else InGameMenu.toggle(i, id);
                    return true;
                }
                row += ROW;
            }
        }
        return false;
    }

    @Override public boolean mouseDragged(Click e, double ox, double oy) {
        if (drag < 0) return super.mouseDragged(e, ox, oy);
        Hud.set("gui.x" + drag, (float) Math.max(0, e.x() / scale() - dx));
        Hud.set("gui.y" + drag, (float) Math.max(0, e.y() / scale() - dy) + scroll);
        return true;
    }

    @Override public boolean mouseReleased(Click e) {
        if (drag >= 0) { Hud.save(); drag = -1; }
        return super.mouseReleased(e);
    }

    @Override public boolean mouseScrolled(double x, double y, double horizontal, double vertical) {
        scroll = Math.max(0, Math.min(200, scroll - (int) (vertical * 15)));
        return true;
    }

    @Override public boolean keyPressed(KeyInput e) {
        if (!search.isFocused()) {
            if (InGameMenu.isMenuKey(e)) { close(); return true; }
            if (e.key() == 'O') { client.setScreen(new net.minecraft.client.gui.screen.option.OptionsScreen(this, client.options)); return true; }
            if (e.key() == 'H') { client.setScreen(new HudEditScreen(this)); return true; }
            if (e.key() == 'L') { Lang.cycle(); return true; }
            if (e.key() == 'R') { Perf.cleanMemory(); return true; }
        }
        return super.keyPressed(e);
    }

    @Override public boolean shouldPause() { return false; }
}
