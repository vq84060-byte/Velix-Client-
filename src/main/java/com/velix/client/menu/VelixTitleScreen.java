package com.velix.client.menu;

import com.velix.client.VelixState;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.TitleScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.pack.PackScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.client.input.CharInput;
import net.minecraft.client.input.KeyInput;
import net.minecraft.client.realms.gui.screen.RealmsMainScreen;
import net.minecraft.text.Text;
import net.minecraft.util.Identifier;


/** Màn hình chính Velix: logo và menu bên trái, Quit ở góc dưới phải. */
public class VelixTitleScreen extends Screen {
    private static final Identifier FULL = Identifier.of("velix", "textures/gui/logo_full.png");
    private static final int FULL_W = 512, FULL_H = 174;
    private static final int CYAN = 0xFF3FE0F0;

    private record Item(String icon, String label, Runnable run) {}

    private final VideoBg bg = VideoBg.SHARED;
    private final AccountDropdown acc = new AccountDropdown();
    private Item[] items;
    private int skinX, picX, topY = 8;
    private static final int LOGO_W = 100, LOGO_H = LOGO_W * FULL_H / FULL_W, LIST_Y = LOGO_H + 22, ITEM_W = 125;

    public VelixTitleScreen() { super(Text.literal("Velix Client")); }

    @Override protected void init() {
        bg.start();
        items = new Item[]{
            new Item("play", "PLAY", () -> client.setScreen(new SelectWorldScreen(this))),
            new Item("multi", "Multiplayer", () -> client.setScreen(new MultiplayerScreen(this))),
            new Item("options", "Options", () -> client.setScreen(new OptionsScreen(this, client.options))),
            new Item("realms", "Realms", () -> client.setScreen(new RealmsMainScreen(this))),
            new Item("mods", "Mods", this::openMods),
            new Item("packs", "Resource Packs", this::openPacks),
        };
        acc.layout(width);
        picX = acc.left() - 22;
        skinX = acc.left() - 44;
    }

    /** Mở danh sách mod của Mod Menu nếu đã cài, không thì mở thư mục mods. */
    private void openMods() {
        try {
            Object screen = Class.forName("com.terraformersmc.modmenu.api.ModMenuApi")
                    .getMethod("createModsScreen", Screen.class).invoke(null, this);
            client.setScreen((Screen) screen);
        } catch (ReflectiveOperationException e) {
            ShotUtil.open(FabricLoader.getInstance().getGameDir().resolve("mods"));
        }
    }

    private void openPacks() {
        client.setScreen(new PackScreen(client.getResourcePackManager(), manager -> {
            client.options.refreshResourcePacks(manager);
            client.setScreen(this);
        }, client.getResourcePackDir(), Text.translatable("resourcePack.title")));
    }

    @Override public void removed() { bg.stop(); }

    @Override public boolean shouldCloseOnEsc() { return false; }
    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {}

    private static boolean in(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }

    private void icon(DrawContext g, String name, int x, int y, int size) {
        g.drawTexture(RenderPipelines.GUI_TEXTURED, Identifier.of("velix", "textures/gui/i_" + name + ".png"),
                x, y, 0f, 0f, size, size, 64, 64, 64, 64);
    }

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        if (!bg.render(g, width, height)) g.fillGradient(0, 0, width, height, 0xFF0A0F1C, 0xFF16213A);

        g.drawTexture(RenderPipelines.GUI_TEXTURED, FULL, 16, 10, 0f, 0f, LOGO_W, LOGO_H, FULL_W, FULL_H, FULL_W, FULL_H);
        g.fill(16, LIST_Y - 8, 16 + ITEM_W, LIST_Y - 7, 0xAAFFFFFF);

        int y = LIST_Y;
        for (int i = 0; i < items.length; i++) {
            boolean big = i == 0;
            int h = big ? 26 : 17, size = big ? 15 : 9;
            boolean hov = in(mx, my, 16, y, ITEM_W, h);
            if (hov) g.fill(16, y, 16 + ITEM_W, y + h, 0x40FFFFFF);
            icon(g, items[i].icon, 20, y + (h - size) / 2, size);
            float scale = big ? 1.7f : 0.95f;
            scaledText(g, items[i].label, 20 + size + 8, y + (h - 8 * scale) / 2f, scale, hov ? CYAN : 0xFFFFFFFF);
            y += h;
        }

        // Quit ở góc dưới phải
        boolean q = in(mx, my, width - 72, height - 28, 64, 20);
        if (q) g.fill(width - 72, height - 28, width - 8, height - 8, 0x40FFFFFF);
        icon(g, "quit", width - 66, height - 24, 12);
        scaledText(g, "Quit", width - 46, height - 22, 0.95f, q ? CYAN : 0xFFFFFFFF);

        iconButton(g, skinX, "skin", mx, my);
        iconButton(g, picX, "picture", mx, my);
        super.render(g, mx, my, dt);
        acc.render(g, bg, width, height, mx, my);
    }

    private void iconButton(DrawContext g, int x, String name, int mx, int my) {
        bg.frost(g, width, height, x, topY, 18, 18);
        SkinScreen.round(g, x, topY, 18, 18, in(mx, my, x, topY, 18, 18) ? 0x60FFFFFF : 0x70101018);
        icon(g, name, x + 4, topY + 4, 10);
    }

    private void scaledText(DrawContext g, String s, float x, float y, float scale, int color) {
        var m = g.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(scale, scale);
        g.drawText(textRenderer, UI.t(s), 0, 0, color, true);
        m.popMatrix();
    }

    @Override public boolean mouseClicked(Click e, boolean dbl) {
        if (acc.mouseClicked(e, dbl)) return true;
        double mx = e.x(), my = e.y();
        if (my >= topY && my < topY + 18) {
            if (mx >= skinX && mx < skinX + 18) { client.setScreen(new SkinScreen(this)); return true; }
            if (mx >= picX && mx < picX + 18) { client.setScreen(new ScreenshotsScreen(this)); return true; }
        }
        // bấm logo: chuyển sang giao diện Minecraft gốc
        if (in(mx, my, 16, 10, LOGO_W, LOGO_H)) {
            VelixState.vanilla = true;
            client.setScreen(new TitleScreen());
            return true;
        }
        if (in(mx, my, width - 72, height - 28, 64, 20)) { client.scheduleStop(); return true; }
        int y = LIST_Y;
        for (int i = 0; i < items.length; i++) {
            int h = i == 0 ? 26 : 17;
            if (in(mx, my, 16, y, ITEM_W, h)) { items[i].run.run(); return true; }
            y += h;
        }
        return super.mouseClicked(e, dbl);
    }

    @Override public boolean keyPressed(KeyInput e) { return acc.keyPressed(e) || super.keyPressed(e); }
    @Override public boolean charTyped(CharInput e) { return acc.charTyped(e) || super.charTyped(e); }
}
