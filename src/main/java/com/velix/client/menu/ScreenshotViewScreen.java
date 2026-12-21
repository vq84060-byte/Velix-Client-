package com.velix.client.menu;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.Click;
import net.minecraft.text.Text;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

/** Xem ảnh phóng to: Copy, Open Folder, Delete, đóng, mũi tên trước/sau. */
public class ScreenshotViewScreen extends Screen {
    private final ScreenshotsScreen parent;
    private final ShotTex tex;
    private final List<Path> list;
    private int idx;

    ScreenshotViewScreen(ScreenshotsScreen parent, ShotTex tex, List<Path> list, int idx) {
        super(Text.literal("Screenshot"));
        this.parent = parent; this.tex = tex; this.list = list; this.idx = idx;
    }

    private final VideoBg bg = VideoBg.SHARED;
    private static final String[] LABELS = {"Sao chép", "Thư mục", "Xóa", "Đóng", "<", ">"};

    @Override protected void init() { bg.start(); }

    @Override public void removed() { bg.stop(); }

    /** x, y, rộng, cao của từng nút theo thứ tự LABELS. */
    private int[] box(int i) {
        if (i < 4) return new int[]{width - 248 + i * 60, height - 27, 56, 20};
        return new int[]{i == 4 ? 8 : width - 28, height / 2 - 10, 20, 20};
    }

    private boolean over(int i, double mx, double my) {
        int[] b = box(i);
        return mx >= b[0] && mx < b[0] + b[2] && my >= b[1] && my < b[1] + b[3];
    }

    @Override public boolean mouseClicked(Click e, boolean dbl) {
        for (int i = 0; i < LABELS.length; i++) {
            if (!over(i, e.x(), e.y()) || list.isEmpty()) continue;
            if (i == 0) ShotUtil.copy(list.get(idx));
            if (i == 1) ShotUtil.reveal(list.get(idx));
            if (i == 2) delete();
            if (i == 3) close();
            if (i == 4) go(-1);
            if (i == 5) go(1);
            return true;
        }
        return super.mouseClicked(e, dbl);
    }

    private void go(int d) { if (!list.isEmpty()) idx = (idx + d + list.size()) % list.size(); }

    private void delete() {
        Path p = list.get(idx);
        try { Files.deleteIfExists(p); } catch (IOException ignored) {}
        tex.drop(p);
        list.remove(p);
        parent.refresh();
        if (list.isEmpty()) { close(); return; }
        if (idx >= list.size()) idx = list.size() - 1;
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {}

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        if (!bg.render(g, width, height)) g.fill(0, 0, width, height, 0xFF0C1120);
        bg.glass(g, width, height, 34, 4, width - 68, height - 38, 0x70101018);
        bg.glass(g, width, height, 6, height - 31, width - 12, 28, 0x70101018);
        if (!list.isEmpty()) {
            Path p = list.get(idx);
            ShotTex.Tex t = tex.get(p);
            int aw = width - 80, ah = height - 60;
            if (t != null) {
                double s = Math.min((double) aw / t.w(), (double) ah / t.h());
                int w = (int) (t.w() * s), h = (int) (t.h() * s);
                g.drawTexture(RenderPipelines.GUI_TEXTURED, t.id(), (width - w) / 2, 10 + (ah - h) / 2, 0f, 0f, w, h, t.w(), t.h(), t.w(), t.h());
            }
            g.drawText(textRenderer, UI.t(ShotUtil.label(p) + "   " + (idx + 1) + "/" + list.size()), 14, height - 20, 0xFFFFFFFF, false);
        }
        for (int i = 0; i < LABELS.length; i++) {
            int[] b = box(i);
            SkinScreen.round(g, b[0], b[1], b[2], b[3], over(i, mx, my) ? 0x70FFFFFF : 0x30FFFFFF);
            g.drawText(textRenderer, UI.t(LABELS[i]), b[0] + (b[2] - textRenderer.getWidth(UI.t(LABELS[i]))) / 2, b[1] + 5, 0xFFFFFFFF, false);
        }
        super.render(g, mx, my, dt);
    }

    @Override public void close() { client.setScreen(parent); }
}
