package com.velix.client.menu;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

/** Danh sách ảnh chụp (F2), có tìm kiếm và Open Folder. */
public class ScreenshotsScreen extends Screen {
    private static final int COLS = 3, GAP = 12, LABEL = 12;
    private final Screen parent;
    private final ShotTex tex = new ShotTex();
    private final VideoBg bg = VideoBg.SHARED;
    private List<Path> all = new ArrayList<>(), shown = new ArrayList<>();
    private TextFieldWidget search;
    private int scroll, cellW, cellH, left, top;

    public ScreenshotsScreen(Screen parent) {
        super(Text.literal("Screenshots"));
        this.parent = parent;
    }

    @Override protected void init() {
        bg.start();
        all = ShotUtil.list();
        search = new TextFieldWidget(textRenderer, width / 2 - 90, 10, 180, 20, Text.literal("search"));
        search.setChangedListener(s -> { scroll = 0; filter(); });
        addSelectableChild(search);
        cellW = Math.min(180, (width - 60 - GAP * (COLS - 1)) / COLS);
        cellH = cellW * 9 / 16;
        left = (width - (cellW * COLS + GAP * (COLS - 1))) / 2;
        top = 44;
        filter();
    }

    private void filter() {
        String q = search == null ? "" : search.getText().toLowerCase();
        shown = new ArrayList<>();
        for (Path p : all) if (q.isEmpty() || ShotUtil.label(p).toLowerCase().contains(q)) shown.add(p);
    }

    void refresh() { all = ShotUtil.list(); filter(); }

    private int rowH() { return cellH + LABEL + GAP; }

    private int maxScroll() {
        int rows = (shown.size() + COLS - 1) / COLS;
        return Math.max(0, rows * rowH() - (height - top - 8));
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {}

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        if (!bg.render(g, width, height)) g.fill(0, 0, width, height, 0xFF0C1120);
        bg.glass(g, width, height, 8, 5, width - 16, 30, 0x70101018);
        SkinScreen.round(g, 12, 10, 20, 20, 0x30FFFFFF);
        g.drawText(textRenderer, UI.t("<"), 19, 15, 0xFFFFFFFF, false);
        g.drawText(textRenderer, UI.t("Ảnh chụp màn hình (" + all.size() + ")"), 38, 15, 0xFFFFFFFF, false);
        SkinScreen.round(g, width / 2 - 90, 10, 180, 20, search.isFocused() ? 0x80000000 : 0x50000000);
        String q = search.getText();
        g.drawText(textRenderer, UI.t(q.isEmpty() && !search.isFocused() ? "Tìm ảnh..." : q + (search.isFocused() ? "|" : "")), width / 2 - 83, 15, 0xFFE0E0EA, false);
        SkinScreen.round(g, width - 102, 10, 90, 20, 0x30FFFFFF);
        g.drawText(textRenderer, UI.t("Mở thư mục"), width - 57 - textRenderer.getWidth(UI.t("Mở thư mục")) / 2, 15, 0xFFFFFFFF, false);
        bg.glass(g, width, height, left - 8, top - 4, cellW * COLS + GAP * (COLS - 1) + 16, height - top - 2, 0x60101018);
        g.enableScissor(0, top - 2, width, height);
        for (int i = 0; i < shown.size(); i++) {
            int x = left + (i % COLS) * (cellW + GAP);
            int y = top + 4 + (i / COLS) * rowH() - scroll;
            if (y + cellH + LABEL < top - 2 || y > height) continue;
            ShotTex.Tex t = tex.get(shown.get(i));
            if (t != null) g.drawTexture(RenderPipelines.GUI_TEXTURED, t.id(), x, y, 0f, 0f, cellW, cellH, t.w(), t.h(), t.w(), t.h());
            else g.fill(x, y, x + cellW, y + cellH, 0xFF22222C);
            if (mx >= x && mx < x + cellW && my >= y && my < y + cellH && my > top - 2) {
                g.fill(x - 1, y - 1, x + cellW + 1, y, 0xFFFFFFFF);
                g.fill(x - 1, y + cellH, x + cellW + 1, y + cellH + 1, 0xFFFFFFFF);
                g.fill(x - 1, y, x, y + cellH, 0xFFFFFFFF);
                g.fill(x + cellW, y, x + cellW + 1, y + cellH, 0xFFFFFFFF);
            }
            String l = ShotUtil.label(shown.get(i));
            g.drawText(textRenderer, UI.t(l), x + (cellW - textRenderer.getWidth(UI.t(l))) / 2, y + cellH + 3, 0xFFDDDDDD, false);
        }
        g.disableScissor();
        super.render(g, mx, my, dt);
    }

    @Override public boolean mouseClicked(Click e, boolean dbl) {
        if (e.y() >= 10 && e.y() < 30) {
            if (e.x() >= 12 && e.x() < 32) { close(); return true; }
            if (e.x() >= width - 102 && e.x() < width - 12) { ShotUtil.openFolder(); return true; }
        }
        if (super.mouseClicked(e, dbl)) return true;
        if (e.y() < top) return false;
        for (int i = 0; i < shown.size(); i++) {
            int x = left + (i % COLS) * (cellW + GAP);
            int y = top + 4 + (i / COLS) * rowH() - scroll;
            if (e.x() >= x && e.x() < x + cellW && e.y() >= y && e.y() < y + cellH) {
                client.setScreen(new ScreenshotViewScreen(this, tex, shown, i));
                return true;
            }
        }
        return false;
    }

    @Override public boolean mouseScrolled(double mx, double my, double sx, double sy) {
        scroll = Math.max(0, Math.min(maxScroll(), scroll - (int) (sy * 30)));
        return true;
    }

    @Override public void removed() { bg.stop(); }

    @Override public void close() { tex.close(); client.setScreen(parent); }
}
