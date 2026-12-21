package com.velix.client.menu;

import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.option.CloudRenderMode;
import net.minecraft.client.option.SimpleOption;
import net.minecraft.particle.ParticlesMode;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.function.Function;

/**
 * Các tối ưu hiệu năng cho máy yếu. Mỗi mục bật sẽ hạ cài đặt xuống mức nhẹ và nhớ giá trị cũ
 * (lưu trong config/velix-perf.txt) để tắt thì trả lại đúng như trước.
 */
public final class Perf {
    private Perf() {}

    public static final String PRESET = "Máy yếu";
    public static final String GFX = "Đồ họa nhẹ";
    public static final String DIST = "Tầm nhìn gần";
    public static final String VSYNC = "Tắt VSync";
    public static final String AUTO = "Tự giảm đồ họa";
    public static final String MENU = "Nền menu tĩnh";

    /** Danh sách mục theo thứ tự hiện trong ClickGUI. */
    public static final String[] MODULES = {PRESET, GFX, DIST, VSYNC, AUTO, MENU};

    private static final Map<String, String> BACKUP = new LinkedHashMap<>();
    private static boolean staticMenu, auto;

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("velix-perf.txt"); }

    // ---------- lưu / đọc giá trị cũ ----------

    private static void loadBackup() {
        BACKUP.clear();
        try {
            for (String line : Files.readAllLines(file())) {
                int i = line.indexOf('=');
                if (i > 0) BACKUP.put(line.substring(0, i), line.substring(i + 1));
            }
        } catch (IOException ignored) {}
    }

    private static void saveBackup() {
        List<String> lines = new ArrayList<>();
        BACKUP.forEach((k, v) -> lines.add(k + "=" + v));
        try { Files.write(file(), lines); } catch (IOException ignored) {}
    }

    // ---------- đặt / trả cài đặt ----------

    /**
     * Lấy tùy chọn video theo tên getter, bằng reflection. Một số tùy chọn (cutout leaves, vignette,
     * weather radius, chunk fade...) chỉ có từ 1.21.11; bản cũ hơn không có thì trả về null và bỏ qua.
     * Dùng MappingResolver để tên Yarn vẫn đúng khi chạy với tên intermediary.
     */
    @SuppressWarnings("unchecked")
    private static <T> SimpleOption<T> opt(net.minecraft.client.option.GameOptions o, String getter) {
        try {
            String name = FabricLoader.getInstance().getMappingResolver().mapMethodName(
                    "named", "net.minecraft.client.option.GameOptions", getter,
                    "()Lnet/minecraft/client/option/SimpleOption;");
            return (SimpleOption<T>) net.minecraft.client.option.GameOptions.class.getMethod(name).invoke(o);
        } catch (Throwable t) {
            return null;
        }
    }

    private static <T> void set(SimpleOption<T> opt, String key, T low, Function<String, T> parse, boolean on) {
        if (opt == null) return;
        try {
            if (on) {
                BACKUP.putIfAbsent(key, String.valueOf(opt.getValue()));
                opt.setValue(low);
            } else {
                String old = BACKUP.remove(key);
                if (old != null) opt.setValue(parse.apply(old));
            }
        } catch (RuntimeException ignored) {
            // một cài đặt lỗi không được làm hỏng các cài đặt còn lại
        }
    }

    private static void setBool(SimpleOption<Boolean> opt, String key, boolean low, boolean on) {
        set(opt, key, low, Boolean::parseBoolean, on);
    }

    private static void setInt(SimpleOption<Integer> opt, String key, int low, boolean on) {
        set(opt, key, low, Integer::parseInt, on);
    }

    private static void setDouble(SimpleOption<Double> opt, String key, double low, boolean on) {
        set(opt, key, low, Double::parseDouble, on);
    }

    /** Enum: lưu số thứ tự (ordinal) để không phụ thuộc tên hằng. */
    private static <E extends Enum<E>> void setEnum(SimpleOption<E> opt, String key, E[] all, int lowOrdinal, boolean on) {
        try {
            if (on) {
                BACKUP.putIfAbsent(key, String.valueOf(opt.getValue().ordinal()));
                opt.setValue(all[lowOrdinal]);
            } else {
                String old = BACKUP.remove(key);
                if (old != null) opt.setValue(all[Integer.parseInt(old)]);
            }
        } catch (RuntimeException ignored) {}
    }

    /** Bật/tắt một mục con (mục chủ dùng applyPreset). */
    public static void apply(String module, boolean on) {
        MinecraftClient c = MinecraftClient.getInstance();
        if (c == null || c.options == null) return;
        if (BACKUP.isEmpty()) loadBackup();
        var o = c.options;
        switch (module) {
            case GFX -> {
                setEnum(o.getParticles(), "particles", ParticlesMode.values(), 2, on);          // Minimal
                setEnum(o.getCloudRenderMode(), "clouds", CloudRenderMode.values(), 0, on);     // Off
                setBool(o.getEntityShadows(), "entityShadows", false, on);
                setBool(o.getAo(), "ao", false, on);
                setInt(o.getBiomeBlendRadius(), "biomeBlend", 0, on);
                setBool(opt(o, "getCutoutLeaves"), "cutoutLeaves", false, on);
                setBool(opt(o, "getImprovedTransparency"), "improvedTransparency", false, on);
                setBool(opt(o, "getVignette"), "vignette", false, on);
                setInt(opt(o, "getWeatherRadius"), "weatherRadius", 3, on);
                setDouble(opt(o, "getChunkFade"), "chunkFade", 0.0, on);
                setInt(opt(o, "getMenuBackgroundBlurriness"), "menuBlur", 0, on);
            }
            case DIST -> {
                setInt(o.getViewDistance(), "viewDistance", 6, on);
                setInt(o.getSimulationDistance(), "simDistance", 5, on);
                setDouble(o.getEntityDistanceScaling(), "entityDistance", 0.5, on);
            }
            case VSYNC -> setBool(o.getEnableVsync(), "vsync", false, on);
            case AUTO -> { auto = on; resetAuto(); }
            case MENU -> staticMenu = on;
            default -> { return; }
        }
        saveBackup();
        c.options.write();
    }

    /** Mục chủ: bật/tắt toàn bộ mục con. */
    public static void applyPreset(boolean on, java.util.Set<String> enabled, Runnable persist) {
        for (String m : MODULES) {
            if (m.equals(PRESET)) continue;
            if (on) enabled.add(m); else enabled.remove(m);
            apply(m, on);
        }
        if (on) enabled.add(PRESET); else enabled.remove(PRESET);
        persist.run();
    }

    /** Gọi lúc khởi động để các công tắc chạy nền (không đụng cài đặt) có hiệu lực. */
    public static void restore(java.util.Collection<String> enabled) {
        staticMenu = enabled.contains(MENU);
        auto = enabled.contains(AUTO);
    }

    public static boolean staticMenu() { return staticMenu; }

    // ---------- dọn RAM ----------

    private static String msg = "";
    private static long msgAt;

    private static long usedMb() {
        Runtime r = Runtime.getRuntime();
        return (r.totalMemory() - r.freeMemory()) >> 20;
    }

    private static long maxMb() { return Runtime.getRuntime().maxMemory() >> 20; }

    /** RAM Java đang dùng / tối đa, dạng ngắn cho HUD. */
    public static String ramShort() { return "RAM " + usedMb() + "/" + maxMb() + " MB"; }

    /** Dòng hiện dưới các nút: kết quả dọn RAM trong 6 giây, sau đó là mức dùng hiện tại. */
    public static String ramLine() {
        if (!msg.isEmpty() && System.currentTimeMillis() - msgAt < 6000) return msg;
        return ramShort();
    }

    private static boolean explicitGcDisabled() {
        try {
            return java.lang.management.ManagementFactory.getRuntimeMXBean().getInputArguments()
                    .contains("-XX:+DisableExplicitGC");
        } catch (Throwable t) {
            return false;
        }
    }

    /**
     * Dọn bộ nhớ thủ công: giải phóng khung hình nền của Velix rồi gọi GC, sau đó báo số RAM trước/sau.
     * Lưu ý: việc này chỉ lấy lại phần rác Java chưa thu hồi, không làm tăng FPS và có thể khựng một nhịp.
     */
    public static void cleanMemory() {
        long before = usedMb();
        VideoBg.SHARED.release();
        System.gc();
        long after = usedMb();
        long freed = Math.max(0, before - after);
        boolean vi = Lang.vi();
        if (explicitGcDisabled()) {
            msg = vi ? "Launcher đã chặn dọn RAM thủ công (-XX:+DisableExplicitGC)"
                     : "Your launcher blocks manual GC (-XX:+DisableExplicitGC)";
        } else {
            msg = vi ? "RAM " + before + " -> " + after + " MB (giải phóng " + freed + " MB)"
                     : "RAM " + before + " -> " + after + " MB (freed " + freed + " MB)";
        }
        msgAt = System.currentTimeMillis();
    }

    // ---------- tự giảm đồ họa theo FPS ----------

    private static int tick, lowStreak, highStreak, base = -1, lastSet = -1, cooldown;

    private static void resetAuto() { base = -1; lastSet = -1; lowStreak = highStreak = 0; cooldown = 0; }

    public static void register() {
        ClientTickEvents.END_CLIENT_TICK.register(c -> {
            if (!auto || c.world == null || c.currentScreen != null || c.options == null) return;
            if (++tick < 20) return; // mỗi giây lấy mẫu một lần
            tick = 0;
            if (cooldown > 0) { cooldown--; return; }

            SimpleOption<Integer> vd = c.options.getViewDistance();
            int cur = vd.getValue();
            if (base < 0 || cur != lastSet) { base = cur; lastSet = cur; } // người chơi tự chỉnh thì lấy mốc mới

            int fps = c.getCurrentFps();
            if (fps < 28) { lowStreak++; highStreak = 0; }
            else if (fps > 75) { highStreak++; lowStreak = 0; }
            else { lowStreak = highStreak = 0; }

            if (lowStreak >= 5 && cur > 4) {            // 5 giây liền dưới 28 FPS: giảm 1 chunk
                lastSet = cur - 1;
                vd.setValue(lastSet);
                lowStreak = 0;
                cooldown = 8;
            } else if (highStreak >= 20 && cur < base) { // 20 giây liền trên 75 FPS: nâng lại 1 chunk
                lastSet = cur + 1;
                vd.setValue(lastSet);
                highStreak = 0;
                cooldown = 8;
            }
        });
    }
}
