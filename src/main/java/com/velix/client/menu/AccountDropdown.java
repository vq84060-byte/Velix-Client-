package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.font.TextRenderer;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;

import java.util.List;

/** Nút tên tài khoản + danh sách thả xuống (đổi nhanh, thêm, xóa). */
public class AccountDropdown {
    private static final int W = 116, ROW = 16;
    private final TextFieldWidget input;
    private boolean open;
    private int x, y;
    private List<AccountStore.Acc> accs = List.of();

    public AccountDropdown() {
        TextRenderer f = MinecraftClient.getInstance().textRenderer;
        input = new TextFieldWidget(f, 0, 0, W - 44, 14, Text.literal("New username"));
        input.setMaxLength(16);
        input.setPlaceholder(Text.literal("New username"));
    }

    public void layout(int screenW) { x = screenW - W - 8; y = 8; }
    public int left() { return x; }

    void render(DrawContext g, VideoBg bg, int sw, int sh, int mx, int my) {
        TextRenderer f = MinecraftClient.getInstance().textRenderer;
        glass(g, bg, sw, sh, x, y, W, 18);
        g.drawText(f, UI.t(AccountStore.currentName()), x + 8, y + 5, 0xFFFFFFFF, false);
        g.drawText(f, UI.t(open ? "^" : "v"), x + W - 12, y + 5, 0xFFAAAAAA, false);
        if (!open) return;
        accs = AccountStore.list();
        int cy = y + 21, h = 14 + accs.size() * ROW + 26;
        glass(g, bg, sw, sh, x, cy, W, h);
        g.drawText(f, UI.t("Tài khoản"), x + 8, cy + 4, 0xFFC0C0D0, false);
        int cur = AccountStore.currentIndex();
        int ry = cy + 14;
        for (int i = 0; i < accs.size(); i++, ry += ROW) {
            boolean sel = i == cur;
            boolean hov = mx >= x && mx <= x + W && my >= ry && my < ry + ROW;
            if (sel || hov) SkinScreen.round(g, x + 4, ry, W - 8, ROW - 1, sel ? 0x50FFFFFF : 0x28FFFFFF);
            g.drawText(f, UI.t(accs.get(i).name()), x + 12, ry + 4, 0xFFFFFFFF, false);
            if (!sel) g.drawText(f, UI.t("×"), x + W - 14, ry + 3, 0xFFD0D0D8, false);
        }
        input.setX(x + 4);
        input.setY(ry + 4);
        SkinScreen.round(g, x + 4, ry + 3, W - 46, 16, input.isFocused() ? 0x70000000 : 0x48000000);
        String typed = input.getText();
        String shown = typed.isEmpty() && !input.isFocused() ? "Tên mới" : typed;
        while (shown.length() > 1 && f.getWidth(UI.t(shown)) > W - 56) shown = shown.substring(1);
        g.drawText(f, UI.t(shown), x + 9, ry + 7, typed.isEmpty() ? 0xFFA0A0B0 : 0xFFFFFFFF, false);
        if (input.isFocused() && System.currentTimeMillis() / 500 % 2 == 0) {
            int cx = x + 9 + (typed.isEmpty() ? 0 : f.getWidth(UI.t(shown)) + 1);
            g.fill(cx, ry + 6, cx + 1, ry + 16, 0xFFFFFFFF);
        }
        int bx = x + W - 38, by = ry + 3;
        SkinScreen.round(g, bx, by, 34, 16, mx >= bx && mx <= bx + 34 && my >= by && my <= by + 16 ? 0x80FFFFFF : 0x40FFFFFF);
        g.drawText(f, UI.t("Thêm"), bx + 17 - f.getWidth(UI.t("Thêm")) / 2, by + 4, 0xFFFFFFFF, false);
    }

    private static void glass(DrawContext g, VideoBg bg, int sw, int sh, int x, int y, int w, int h) {
        bg.frost(g, sw, sh, x, y, w, h);
        SkinScreen.round(g, x, y, w, h, 0x70101018);
    }

    public boolean mouseClicked(Click e, boolean dbl) {
        double mx = e.x(), my = e.y();
        if (mx >= x && mx <= x + W && my >= y && my <= y + 18) { open = !open; input.setFocused(false); return true; }
        if (!open) return false;
        int cy = y + 20, ry = cy + 14;
        for (int i = 0; i < accs.size(); i++, ry += ROW) {
            if (my >= ry && my < ry + ROW && mx >= x && mx <= x + W) {
                if (mx >= x + W - 20 && i != AccountStore.currentIndex()) AccountStore.remove(i);
                else AccountStore.select(i);
                return true;
            }
        }
        int bx = x + W - 38, by = ry + 3;
        if (mx >= bx && mx <= bx + 34 && my >= by && my <= by + 16) { doAdd(); return true; }
        if (input.mouseClicked(e, dbl)) { input.setFocused(true); return true; }
        input.setFocused(false);
        if (mx >= x && mx <= x + W && my >= cy && my <= cy + 14 + accs.size() * ROW + 26) return true;
        open = false;
        return false;
    }

    private void doAdd() { if (AccountStore.add(input.getText())) input.setText(""); }

    public boolean keyPressed(KeyInput e) {
        if (open && input.isFocused()) {
            if (e.key() == 257 || e.key() == 335) { doAdd(); return true; }
            return input.keyPressed(e);
        }
        return false;
    }

    public boolean charTyped(CharInput e) { return open && input.isFocused() && input.charTyped(e); }
}
