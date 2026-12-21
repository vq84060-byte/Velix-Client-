package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import javax.imageio.ImageIO;
import java.awt.image.BufferedImage;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.InputStream;
import java.util.concurrent.ArrayBlockingQueue;
import java.util.concurrent.BlockingQueue;

/**
 * Nền động: đọc gói khung hình JPEG (assets/velix/bg/bg.bin), giải mã ở luồng riêng,
 * cập nhật vào 1 texture duy nhất. Gọi start() khi mở màn hình, stop() khi đóng.
 */
final class VideoBg {
    private static final Identifier BIN = Identifier.of("velix", "bg/bg.bin");
    private static final Identifier TEX = Identifier.of("velix", "bg/frame");
    private static final long FRAME_NS = 70_000_000L;

    private static final Identifier FROST = Identifier.of("velix", "bg/frost");
    private static final int BW = 240, BH = 135;
    private NativeImageBackedTexture frost;
    private int[] lastPx;
    private boolean stale;
    static final VideoBg SHARED = new VideoBg();
    private int nextFrame;
    private byte[][] frames;
    private int w, h;
    private NativeImage image;
    private NativeImageBackedTexture texture;
    private BlockingQueue<int[]> queue;
    private volatile boolean running;
    private Thread thread;
    private long acc, last;
    private boolean failed;

    void start() {
        if (failed || running || Perf.staticMenu()) return;
        try {
            if (frames == null) load();
            image = new NativeImage(w, h, false);
            texture = new NativeImageBackedTexture(() -> "velix_bg", image);
            MinecraftClient.getInstance().getTextureManager().registerTexture(TEX, texture);
            frost = new NativeImageBackedTexture(() -> "velix_frost", new NativeImage(BW, BH, true));
            MinecraftClient.getInstance().getTextureManager().registerTexture(FROST, frost);
            stale = true;
            queue = new ArrayBlockingQueue<>(3);
            running = true;
            last = System.nanoTime();
            thread = new Thread(this::decodeLoop, "velix-bg");
            thread.setDaemon(true);
            thread.start();
            if (lastPx != null) show(lastPx);
        } catch (Throwable t) {
            failed = true;
            running = false;
        }
    }

    private void load() throws Exception {
        try (InputStream raw = MinecraftClient.getInstance().getResourceManager().getResource(BIN).orElseThrow().getInputStream();
             DataInputStream in = new DataInputStream(raw)) {
            int n = in.readInt();
            w = in.readInt();
            h = in.readInt();
            frames = new byte[n][];
            for (int i = 0; i < n; i++) {
                int len = in.readInt();
                frames[i] = new byte[len];
                in.readFully(frames[i]);
            }
        }
    }

    private void decodeLoop() {
        try {
            while (running) {
                BufferedImage bi = ImageIO.read(new ByteArrayInputStream(frames[nextFrame]));
                int[] px = new int[w * h];
                bi.getRGB(0, 0, w, h, px, 0, w);
                queue.put(px); // chặn khi hàng đợi đầy
                nextFrame = (nextFrame + 1) % frames.length;
            }
        } catch (InterruptedException ignored) {
        } catch (Throwable t) {
            if (running && Thread.currentThread() == thread) failed = true;
        }
    }

    /** Giải phóng toàn bộ khung hình đã nạp (khoảng 13MB) khi không dùng nền động. */
    void release() {
        if (running) return;
        frames = null;
        lastPx = null;
        nextFrame = 0;
    }

    void stop() {
        running = false;
        if (thread != null) thread.interrupt();
        thread = null;
        if (texture != null) {
            MinecraftClient.getInstance().getTextureManager().destroyTexture(TEX);
            texture = null;
            image = null;
            MinecraftClient.getInstance().getTextureManager().destroyTexture(FROST);
            frost = null;
        }
        if (queue != null) queue.clear();
        if (Perf.staticMenu()) release();
    }

    /** Kính mờ: vẽ lại đúng vùng nền phía sau khung (đã làm nhòe), cắt theo góc bo. */
    void frost(DrawContext g, int sw, int sh, int x, int y, int w, int h) {
        if (frost == null || lastPx == null) return;
        if (stale) blur();
        int k = Math.max(1, (int) MinecraftClient.getInstance().getWindow().getScaleFactor());
        double s = Math.max((double) sw / this.w, (double) sh / this.h) * k;
        int dw = (int) Math.ceil(this.w * s), dh = (int) Math.ceil(this.h * s);
        int W = w * k, H = h * k, r = Math.min(5 * k, H / 2);
        var m = g.getMatrices();
        m.pushMatrix();
        m.scale(1f / k, 1f / k);
        for (int i = 0; i <= r * 2; i++) {
            boolean middle = i == r * 2;
            int row = middle ? r : i < r ? i : H - 2 * r + i;
            int d = Math.min(row, H - 1 - row);
            int in = d >= r ? 0 : r - (int) Math.round(Math.sqrt(r * r - (r - d - 0.5) * (r - d - 0.5)));
            g.enableScissor(x * k + in, y * k + row, x * k + W - in, y * k + (middle ? H - r : row + 1));
            g.drawTexture(RenderPipelines.GUI_TEXTURED, FROST, (sw * k - dw) / 2, (sh * k - dh) / 2, 0f, 0f, dw, dh, BW, BH, BW, BH);
            g.disableScissor();
        }
        m.popMatrix();
    }

    private void blur() {
        int[] a = new int[BW * BH], b = new int[BW * BH];
        for (int y = 0; y < BH; y++)
            for (int x = 0; x < BW; x++) a[y * BW + x] = lastPx[(y * h / BH) * w + x * w / BW];
        for (int pass = 0; pass < 2; pass++) {
            line(a, b, BW, BH, 1, BW);
            line(b, a, BH, BW, BW, 1);
        }
        NativeImage out = frost.getImage();
        for (int y = 0; y < BH; y++)
            for (int x = 0; x < BW; x++) out.setColorArgb(x, y, a[y * BW + x]);
        frost.upload();
        stale = false;
    }

    /** Box blur một chiều, bán kính 4. */
    private static void line(int[] src, int[] dst, int len, int lines, int step, int next) {
        for (int l = 0; l < lines; l++)
            for (int i = 0; i < len; i++) {
                int r = 0, g = 0, b = 0;
                for (int o = -4; o <= 4; o++) {
                    int c = src[l * next + Math.max(0, Math.min(len - 1, i + o)) * step];
                    r += c >> 16 & 255; g += c >> 8 & 255; b += c & 255;
                }
                dst[l * next + i * step] = 0xFF000000 | r / 9 << 16 | g / 9 << 8 | b / 9;
            }
    }

    private void show(int[] px) {
        for (int y = 0; y < h; y++)
            for (int x = 0; x < w; x++)
                image.setColorArgb(x, y, px[y * w + x] | 0xFF000000);
        texture.upload();
        lastPx = px;
        stale = true;
    }

    /** Khung kính mờ bo góc. */
    void glass(DrawContext g, int sw, int sh, int x, int y, int w, int h, int tint) {
        frost(g, sw, sh, x, y, w, h);
        SkinScreen.round(g, x, y, w, h, tint);
    }

    /** Vẽ phủ kín màn hình (cover). Trả về false nếu chưa có nền (để vẽ nền dự phòng). */
    boolean render(DrawContext g, int sw, int sh) {
        if (!running || texture == null || failed) return false;
        long now = System.nanoTime();
        acc += now - last;
        last = now;
        if (acc >= FRAME_NS) {
            int[] px = queue.poll();
            if (px != null) {
                acc = Math.min(acc - FRAME_NS, FRAME_NS);
                show(px);
            } else acc = FRAME_NS;
        }
        double s = Math.max((double) sw / w, (double) sh / h);
        int dw = (int) Math.ceil(w * s), dh = (int) Math.ceil(h * s);
        g.drawTexture(RenderPipelines.GUI_TEXTURED, TEX, (sw - dw) / 2, (sh - dh) / 2, 0f, 0f, dw, dh, w, h, w, h);
        return true;
    }
}
