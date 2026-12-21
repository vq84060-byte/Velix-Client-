package com.velix.client.menu;

import net.minecraft.client.gl.RenderPipelines;
import net.minecraft.client.gui.Click;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.client.input.KeyInput;
import net.minecraft.text.Text;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.fabricmc.loader.api.FabricLoader;
import org.joml.Matrix3x2f;
import org.lwjgl.util.tinyfd.TinyFileDialogs;

import java.io.*;
import java.net.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.regex.*;

/** Tủ skin: mô hình 3D xoay được, skin của bạn, skin phổ biến từ NovaSkin. */
public class SkinScreen extends Screen {
    private static final int CYAN = 0xFF3FE0F0, GREY = 0xFFA0A8B8;
    private static final String NOVA = "https://minecraft.novaskin.me";
    private record Skin(String name, byte[] png, Identifier id, int h) {}

    private final Screen parent;
    private final List<Skin> mine = new ArrayList<>();
    /** Một danh sách trên web: phổ biến, hoặc kết quả của một từ khóa. */
    private static final class Feed {
        final String path;
        final Map<Integer, List<Skin>> pages = new HashMap<>();
        final LinkedHashMap<String, String> posts = new LinkedHashMap<>();
        int after;
        boolean loading, failed, end;
        Feed(String path) { this.path = path; }
    }
    private final Feed popularFeed = new Feed("/skins?lang=vi&after=");
    private Feed feed = popularFeed;
    private TextFieldWidget search;
    private final Map<Integer, Skin> cache = new HashMap<>();
    private final List<Identifier> made = new ArrayList<>();
    private final VideoBg bg = VideoBg.SHARED;
    private Skin current;
    private float yaw = 0.45f, pitch = -0.15f;
    private double lastX, lastY;
    private long lastDrag;
    private boolean turning, slim;
    private volatile boolean closed;
    private int page, myPage, askDelete = -1;
    private int pw, rx, cw, ch, myY = 44, popY;

    public SkinScreen(Screen parent) { super(UI.t("Skin")); this.parent = parent; }

    private static Path dir() { return FabricLoader.getInstance().getGameDir().resolve("velix-skins"); }

    @Override protected void init() {
        pw = Math.max(130, width * 3 / 10);
        rx = pw + 14;
        cw = Math.min(56, (width - rx - 6) / 5 - 4);
        ch = Math.max(40, Math.min(66, (height - myY - 56) / 3));
        popY = myY + ch + 22;
        String typed = search == null ? "" : search.getText();
        search = new TextFieldWidget(textRenderer, rx + 82, popY - 16, searchW(), 13, Text.literal("search"));
        search.setMaxLength(32);
        search.setText(typed);
        addSelectableChild(search);
        bg.start();
        reload();
        loadPage();
    }

    private Skin make(String name, byte[] png) {
        Skin c = cache.get(Arrays.hashCode(png));
        if (c != null) return new Skin(name, png, c.id, c.h);
        try {
            NativeImage img = NativeImage.read(new ByteArrayInputStream(png));
            if (img.getWidth() != 64 || (img.getHeight() != 64 && img.getHeight() != 32)) { img.close(); return null; }
            Identifier id = Identifier.of("velix", "skins/" + UUID.randomUUID());
            client.getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "velix_skin", img));
            made.add(id);
            Skin made1 = new Skin(name, png, id, img.getHeight());
            cache.put(Arrays.hashCode(png), made1);
            return made1;
        } catch (Exception e) { return null; }
    }

    private void addMine(String name, byte[] png) {
        if (png == null || mine.stream().anyMatch(s -> Arrays.equals(s.png, png))) return;
        Skin s = make(name, png);
        if (s != null) mine.add(s);
    }

    private void reload() {
        mine.clear();
        List<AccountStore.Acc> accs = AccountStore.list();
        for (int i = 0; i < accs.size(); i++) addMine(accs.get(i).name(), AccountStore.skinPng(i));
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir(), "*.png")) {
            for (Path f : files) addMine(f.getFileName().toString().replaceAll("^cu-|(-[0-9a-f]+)?[.]png$", ""), Files.readAllBytes(f));
        } catch (IOException ignored) {}
        mine.sort(Comparator.comparingInt(s -> Arrays.hashCode(s.png)));
        byte[] now = AccountStore.skinPng(AccountStore.currentIndex());
        current = mine.stream().filter(s -> Arrays.equals(s.png, now)).findFirst().orElse(null);
        slim = !accs.isEmpty() && AccountStore.slim(AccountStore.currentIndex());
    }

    private void keep(String name, byte[] png) {
        try {
            Files.createDirectories(dir());
            String tail = "-" + Integer.toHexString(Arrays.hashCode(png)) + ".png";
            try (DirectoryStream<Path> same = Files.newDirectoryStream(dir(), "*" + tail)) {
                if (same.iterator().hasNext()) return;
            }
            Path f = dir().resolve(name.replaceAll("[^A-Za-z0-9_ -]", "_") + tail);
            if (!Files.exists(f)) Files.write(f, png);
        } catch (IOException ignored) {}
    }

    /** Trang bị cho tài khoản đang dùng; skin cũ được cất vào thư mục velix-skins. */
    private void equip(String name, byte[] png) {
        if (AccountStore.list().isEmpty()) return;
        int i = AccountStore.currentIndex();
        byte[] old = AccountStore.skinPng(i);
        if (old != null) keep("cu-" + AccountStore.currentName(), old);
        keep(name, png);
        AccountStore.setSkin(i, png);
        reload();
    }

    private void delete(Skin s) {
        try (DirectoryStream<Path> files = Files.newDirectoryStream(dir(), "*.png")) {
            for (Path f : files) if (Arrays.equals(Files.readAllBytes(f), s.png)) Files.delete(f);
        } catch (IOException ignored) {}
        AccountStore.removeSkin(s.png);
        reload();
    }

    private void addFile(Path f) {
        try {
            byte[] png = Files.readAllBytes(f);
            Skin test = make("", png);
            if (test == null) return;
            equip(f.getFileName().toString().replaceAll("(?i)[.]png$", ""), png);
        } catch (IOException ignored) {}
    }

    private static byte[] get(String url) throws IOException {
        HttpURLConnection c = (HttpURLConnection) URI.create(url).toURL().openConnection();
        c.setRequestProperty("User-Agent", "Mozilla/5.0 VelixClient");
        c.setConnectTimeout(8000);
        c.setReadTimeout(8000);
        try (InputStream in = c.getInputStream()) { return in.readNBytes(2_000_000); }
    }

    /** Tải đúng 10 skin của trang đang xem. */
    private void loadPage() {
        int p = page;
        Feed f = feed;
        if (f.loading || f.pages.containsKey(p)) return;
        f.loading = true;
        f.failed = false;
        new Thread(() -> {
            List<String> names = new ArrayList<>();
            List<byte[]> data = new ArrayList<>();
            try {
                Pattern link = Pattern.compile("/post/([A-Za-z0-9]+)/([A-Za-z0-9_-]+)");
                while (!f.end && !closed && f.posts.size() < (p + 1) * 10) {
                    Matcher m = link.matcher(new String(get(NOVA + f.path + f.after), StandardCharsets.UTF_8));
                    int before = f.posts.size();
                    while (m.find()) f.posts.put(m.group(), m.group(2));
                    f.after += 24;
                    f.end = f.posts.size() == before;
                }
                for (var post : new ArrayList<>(f.posts.entrySet()).subList(Math.min(p * 10, f.posts.size()), Math.min(p * 10 + 10, f.posts.size()))) {
                    if (closed) return;
                    try {
                        Matcher t = Pattern.compile("https://t[.]novaskin[.]me/[0-9a-f]+").matcher(new String(get(NOVA + post.getKey()), StandardCharsets.UTF_8));
                        if (!t.find()) continue;
                        data.add(get(t.group()));
                        names.add(post.getValue());
                    } catch (IOException ignored) {}
                }
            } catch (Exception ignored) {}
            client.execute(() -> {
                f.loading = false;
                if (closed) return;
                List<Skin> out = new ArrayList<>();
                for (int i = 0; i < data.size(); i++) {
                    Skin s = make(names.get(i), data.get(i));
                    if (s != null) out.add(s);
                }
                if (out.isEmpty()) f.failed = true;
                else f.pages.put(p, out);
                if (feed == f && page != p) loadPage();
            });
        }, "velix-skins").start();
    }

    private int searchW() { return Math.max(60, Math.min(120, width - rx - 126)); }

    /** Tìm theo thẻ trên NovaSkin; ô trống thì quay về skin phổ biến. */
    private void find() {
        String q = search.getText().trim().toLowerCase(Locale.ROOT);
        page = 0;
        if (q.isEmpty()) feed = popularFeed;
        else feed = new Feed("/tag/" + URLEncoder.encode(q, StandardCharsets.UTF_8).replace("+", "%20") + "?after=");
        loadPage();
    }

    private void drawSearch(DrawContext g, int mx, int my) {
        int x = rx + 82, y = popY - 16, w = searchW();
        SkinScreen.round(g, x, y, w, 13, search.isFocused() ? 0x90000000 : 0x55000000);
        String typed = search.getText(), shown = typed.isEmpty() && !search.isFocused() ? "Tên skin..." : typed;
        while (shown.length() > 1 && textRenderer.getWidth(UI.t(shown)) > w - 22) shown = shown.substring(1);
        if (search.isFocused() && System.currentTimeMillis() / 500 % 2 == 0) shown += "|";
        g.drawText(textRenderer, UI.t(shown), x + 5, y + 3, typed.isEmpty() ? GREY : 0xFFFFFFFF, false);
        if (!typed.isEmpty()) g.drawText(textRenderer, UI.t("×"), x + w - 10, y + 2, GREY, false);
        round(g, x + w + 3, y, 30, 13, in(mx, my, x + w + 3, y, 30, 13) ? 0x80FFFFFF : 0x40FFFFFF);
        center(g, "Tìm", x + w + 18, y + 3, 0xFFFFFFFF);
    }

    @Override public boolean keyPressed(KeyInput e) {
        if (search.isFocused() && (e.key() == 257 || e.key() == 335)) { find(); return true; }
        return super.keyPressed(e);
    }

    /** Vẽ nhân vật 3D: mỗi mặt hộp là một phép biến đổi 2D (chiếu song song). */
    private void model(DrawContext g, Skin s, float cx, float cy, float k, float a, float b, boolean thin) {
        int aw = thin ? 3 : 4;
        boolean old = s.h == 32;
        float[][] parts = {
            {0, -12, 8, 8, 8, 0, 0}, {0, -2, 8, 12, 4, 16, 16},
            {-4 - aw / 2f, -2, aw, 12, 4, 40, 16}, {4 + aw / 2f, -2, aw, 12, 4, old ? 40 : 32, old ? 16 : 48},
            {-2, 10, 4, 12, 4, 0, 16}, {2, 10, 4, 12, 4, old ? 0 : 16, old ? 16 : 48}};
        Arrays.sort(parts, Comparator.comparingDouble(q -> rot(q[0], q[1], 0, a, b)[2]));
        for (float[] q : parts) {
            box(g, s, q, 1f, q[5], cx, cy, k, a, b);
            if (q[5] == 0 && q[6] == 0) box(g, s, q, 1.12f, 32, cx, cy, k, a, b);
        }
    }

    private static float[] rot(float x, float y, float z, float a, float b) {
        float X = (float) (x * Math.cos(a) + z * Math.sin(a)), Z = (float) (z * Math.cos(a) - x * Math.sin(a));
        return new float[]{X, (float) (y * Math.cos(b) - Z * Math.sin(b)), (float) (y * Math.sin(b) + Z * Math.cos(b))};
    }

    private void box(DrawContext g, Skin s, float[] q, float grow, float tu, float cx, float cy, float k, float a, float b) {
        int w = (int) q[2], h = (int) q[3], d = (int) q[4], u = (int) tu, v = (int) q[6];
        float x0 = q[0] - w * grow / 2, x1 = q[0] + w * grow / 2, y0 = q[1] - h * grow / 2, y1 = q[1] + h * grow / 2, z = d * grow / 2;
        // gốc (x,y,z), trục ngang, trục dọc, vùng ảnh (u,v,rộng,cao)
        float[][] f = {
            {x0, y0, z, 1, 0, 0, 0, 1, 0, u + d, v + d, w, h}, {x1, y0, -z, -1, 0, 0, 0, 1, 0, u + 2 * d + w, v + d, w, h},
            {x0, y0, -z, 0, 0, 1, 0, 1, 0, u, v + d, d, h}, {x1, y0, z, 0, 0, -1, 0, 1, 0, u + d + w, v + d, d, h},
            {x0, y0, -z, 1, 0, 0, 0, 0, 1, u + d, v, w, d}, {x0, y1, z, 1, 0, 0, 0, 0, -1, u + d + w, v, w, d}};
        for (float[] e : f) {
            float[] o = rot(e[0], e[1], e[2], a, b), i = rot(e[3], e[4], e[5], a, b), j = rot(e[6], e[7], e[8], a, b);
            if (i[0] * j[1] - i[1] * j[0] <= 0.001f) continue;
            float n = k * grow;
            var m = g.getMatrices();
            m.pushMatrix();
            m.mul(new Matrix3x2f(i[0] * n, i[1] * n, j[0] * n, j[1] * n, cx + o[0] * k, cy + o[1] * k));
            g.drawTexture(RenderPipelines.GUI_TEXTURED, s.id, 0, 0, e[9], e[10], (int) e[11], (int) e[12], (int) e[11], (int) e[12], 64, s.h);
            m.popMatrix();
        }
    }

    private static boolean in(double mx, double my, int x, int y, int w, int h) { return mx >= x && mx < x + w && my >= y && my < y + h; }

    /** Khung bo góc, vẽ theo điểm ảnh thật nên góc mịn. */
    static void round(DrawContext g, int x, int y, int w, int h, int color) {
        int k = Math.max(1, (int) net.minecraft.client.MinecraftClient.getInstance().getWindow().getScaleFactor());
        int r = Math.min(5 * k, h * k / 2), W = w * k, H = h * k;
        var m = g.getMatrices();
        m.pushMatrix();
        m.translate(x, y);
        m.scale(1f / k, 1f / k);
        for (int i = 0; i < r; i++) {
            int in = r - (int) Math.round(Math.sqrt(r * r - (r - i - 0.5) * (r - i - 0.5)));
            g.fill(in, i, W - in, i + 1, color);
            g.fill(in, H - i - 1, W - in, H - i, color);
        }
        g.fill(0, r, W, H - r, color);
        m.popMatrix();
    }

    private void button(DrawContext g, String label, int x, int y, int w, int mx, int my) {
        round(g, x, y, w, 18, in(mx, my, x, y, w, 18) ? 0x60FFFFFF : 0x28FFFFFF);
        center(g, label, x + w / 2, y + 5, 0xFFFFFFFF);
    }

    private void center(DrawContext g, String s, int x, int y, int color) {
        g.drawText(textRenderer, UI.t(s), x - textRenderer.getWidth(UI.t(s)) / 2, y, color, false);
    }

    private int perRow() { return 5; }
    private int cardX(int i) { return rx + i % perRow() * (cw + 4); }
    private int popRow(int i) { return popY + i / perRow() * (ch + 4); }
    private int myPages() { return Math.max(1, (mine.size() + 4) / 5); }

    private void card(DrawContext g, Skin s, int x, int y, int mx, int my) {
        round(g, x, y, cw, ch, in(mx, my, x, y, cw, ch) ? 0x48FFFFFF : s == current ? 0x503FE0F0 : 0x1CFFFFFF);
        model(g, s, x + cw / 2f, y + (ch - 8) * 0.48f, (ch - 14) / 33f, 0.35f, -0.1f, false);
        String name = s.name;
        while (name.length() > 1 && textRenderer.getWidth(UI.t(name)) > cw - 6) name = name.substring(0, name.length() - 1);
        center(g, name, x + cw / 2, y + ch - 10, s == current ? CYAN : GREY);
    }

    /** Hàng chuyển trang: < số > */
    private void pager(DrawContext g, int y, String text, int mx, int my) {
        button(g, "<", width - 76, y, 18, mx, my);
        center(g, text, width - 42, y + 5, GREY);
        button(g, ">", width - 26, y, 18, mx, my);
    }

    @Override public void renderBackground(DrawContext c, int mx, int my, float d) {}

    @Override public void render(DrawContext g, int mx, int my, float dt) {
        if (turning) {
            yaw += (float) (mx - lastX) * 0.05f;
            pitch += (float) (lastY - my) * 0.03f;
            lastX = mx;
            lastY = my;
            lastDrag = System.currentTimeMillis();
        } else if (System.currentTimeMillis() - lastDrag > 3000) {
            yaw = (float) ((yaw + 0.008f) % (Math.PI * 2));
        }
        if (!bg.render(g, width, height)) g.fillGradient(0, 0, width, height, 0xFF0C1120, 0xFF151D33);
        bg.glass(g, width, height, 6, 4, 118, 25, 0x70101018);
        button(g, "<", 10, 8, 18, mx, my);
        g.drawText(textRenderer, UI.t("Skin nhân vật"), 36, 13, 0xFFFFFFFF, false);

        bg.glass(g, width, height, 10, 32, pw - 10, height - 40, 0x70101018);
        bg.glass(g, width, height, rx - 6, 21, width - rx, popY - 37, 0x70101018);
        bg.glass(g, width, height, rx - 6, popY - 15, width - rx, height - popY + 13, 0x70101018);
        int mid = (10 + pw) / 2;
        if (current != null) model(g, current, mid, height / 2f - 8, Math.min((height - 100) / 36f, (pw - 54) / 16f), yaw, pitch, slim);
        else center(g, "Chưa có skin", mid, height / 2, GREY);
        button(g, "<", 14, height / 2 - 9, 18, mx, my);
        button(g, ">", pw - 22, height / 2 - 9, 18, mx, my);
        center(g, AccountStore.currentName(), mid, height - 46, 0xFFFFFFFF);
        int half = (pw - 22) / 2;
        button(g, "Thêm skin", 14, height - 30, half, mx, my);
        button(g, slim ? "Slim" : "Classic", 18 + half, height - 30, half, mx, my);

        g.drawText(textRenderer, UI.t("Skin của bạn"), rx, 31, 0xFFFFFFFF, false);
        myPage = Math.min(myPage, myPages() - 1);
        pager(g, 24, (myPage + 1) + "/" + myPages(), mx, my);
        for (int i = 0; i < 5 && myPage * 5 + i < mine.size(); i++) {
            int n = myPage * 5 + i, x = cardX(i);
            card(g, mine.get(n), x, myY, mx, my);
            if (askDelete == n) { round(g, x + 2, myY + 2, cw - 4, 13, 0xFFE0475B); center(g, "Xóa?", x + cw / 2, myY + 4, 0xFFFFFFFF); }
            else if (in(mx, my, x, myY, cw, ch)) { round(g, x + cw - 13, myY + 2, 11, 11, 0xFFE0475B); center(g, "×", x + cw - 7, myY + 3, 0xFFFFFFFF); }
        }

        g.drawText(textRenderer, UI.t("Skin phổ biến"), rx, popY - 12, 0xFFFFFFFF, false);
        drawSearch(g, mx, my);
        List<Skin> list = feed.pages.get(page);
        for (int i = 0; i < 10; i++) {
            if (list == null) round(g, cardX(i), popRow(i), cw, ch, 0x10FFFFFF);
            else if (i < list.size()) card(g, list.get(i), cardX(i), popRow(i), mx, my);
        }
        if (feed.failed && list == null) {
            if (feed.posts.isEmpty() && feed != popularFeed) center(g, "Không tìm thấy skin", cardX(2) + cw / 2, popY + ch - 24, 0xFFFFFFFF);
            button(g, "Thử lại", cardX(2), popY + ch - 7, cw, mx, my);
        }
        pager(g, popRow(5) + ch + 3, String.valueOf(page + 1), mx, my);
    }

    private void step(int d) {
        if (mine.isEmpty()) return;
        int i = mine.indexOf(current);
        Skin s = mine.get(Math.floorMod(i < 0 ? 0 : i + d, mine.size()));
        equip(s.name, s.png);
    }

    @Override public boolean mouseClicked(Click e, boolean dbl) {
        double mx = e.x(), my = e.y();
        int half = (pw - 22) / 2, asked = askDelete;
        askDelete = -1;
        int sx = rx + 82, sw = searchW();
        boolean onBox = in(mx, my, sx, popY - 16, sw, 13);
        setFocused(onBox ? search : null);
        if (onBox) {
            if (mx >= sx + sw - 13 && !search.getText().isEmpty()) { search.setText(""); find(); }
            return true;
        }
        if (in(mx, my, sx + sw + 3, popY - 16, 30, 13)) { find(); return true; }
        if (in(mx, my, 10, 8, 18, 18)) { close(); return true; }
        if (in(mx, my, 14, height - 30, half, 18)) {
            new Thread(() -> {
                String path = TinyFileDialogs.tinyfd_openFileDialog(Lang.tr("Chọn skin PNG"), "", null, null, false);
                if (path != null) client.execute(() -> { if (!closed) addFile(Path.of(path)); });
            }, "velix-pick").start();
            return true;
        }
        if (in(mx, my, 18 + half, height - 30, half, 18)) {
            slim = !slim;
            AccountStore.setSlim(AccountStore.currentIndex(), slim);
            return true;
        }
        if (in(mx, my, 14, height / 2 - 9, 18, 18)) { step(-1); return true; }
        if (in(mx, my, pw - 22, height / 2 - 9, 18, 18)) { step(1); return true; }
        if (in(mx, my, 10, 32, pw - 10, height - 82)) { turning = true; lastX = mx; lastY = my; return true; }
        if (in(mx, my, width - 76, 24, 18, 18)) { myPage = Math.max(0, myPage - 1); return true; }
        if (in(mx, my, width - 26, 24, 18, 18)) { myPage = Math.min(myPages() - 1, myPage + 1); return true; }
        for (int i = 0; i < 5 && myPage * 5 + i < mine.size(); i++) {
            int n = myPage * 5 + i, x = cardX(i);
            if (!in(mx, my, x, myY, cw, ch)) continue;
            if (asked == n && my < myY + 16) delete(mine.get(n));
            else if (in(mx, my, x + cw - 13, myY + 2, 11, 11)) askDelete = n;
            else equip(mine.get(n).name, mine.get(n).png);
            return true;
        }
        int pagerY = popRow(5) + ch + 3;
        if (in(mx, my, width - 76, pagerY, 18, 18)) { if (page > 0) { page--; loadPage(); } return true; }
        if (in(mx, my, width - 26, pagerY, 18, 18)) { if (feed.pages.containsKey(page)) { page++; loadPage(); } return true; }
        List<Skin> list = feed.pages.get(page);
        if (list == null && feed.failed && in(mx, my, cardX(2), popY + ch - 7, cw, 18)) { loadPage(); return true; }
        for (int i = 0; list != null && i < list.size(); i++)
            if (in(mx, my, cardX(i), popRow(i), cw, ch)) { equip(list.get(i).name, list.get(i).png); return true; }
        return false;
    }

    @Override public boolean mouseReleased(Click e) { turning = false; return true; }

    @Override public void removed() { bg.stop(); }

    @Override public void onFilesDropped(List<Path> paths) { if (!paths.isEmpty()) addFile(paths.get(0)); }

    @Override public void close() {
        closed = true;
        made.forEach(id -> client.getTextureManager().destroyTexture(id));
        client.setScreen(parent);
    }
}
