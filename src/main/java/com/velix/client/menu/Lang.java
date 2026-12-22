package com.velix.client.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Locale;
import java.util.Map;

/**
 * Song ngữ Việt / Anh. Chuỗi gốc trong code là tiếng Việt (cũng là khóa lưu trong config),
 * hàm tr() đổi sang tiếng Anh khi cần. Chế độ: Tự động (theo ngôn ngữ game), Tiếng Việt, English.
 */
public final class Lang {
    private Lang() {}

    public enum Mode { AUTO, VI, EN }

    private static Mode mode = Mode.EN;

    /** {tiếng Việt, English} */
    private static final String[][] VI_EN = {
        // hiệu ứng hình ảnh
        {"Hình ảnh", "Visuals"}, {"Hạ thấp: ", "Lower: "}, {"Độ đậm: ", "Opacity: "}, {"Tốc độ: ", "Speed: "},
        {"Số hạt: ", "Particles: "}, {"Cỡ hạt: ", "Particle size: "}, {"Số lượng: ", "Amount: "}, {"Bán kính: ", "Radius: "},
        {"Tầm sương: ", "Fog distance: "}, {"Màu: ", "Color: "}, {"Kiểu: ", "Type: "},
        {"Chí mạng", "Critical"}, {"Phép thuật", "Magic"}, {"Tia sáng", "Sparks"}, {"Trái tim", "Hearts"}, {"Lửa", "Flame"},
        {"Tím", "Purple"}, {"Xanh ngọc", "Cyan"}, {"Hồng", "Pink"}, {"Đỏ", "Red"}, {"Cam", "Orange"},
        {"Xanh lá", "Green"}, {"Xanh đêm", "Night blue"}, {"Trắng", "White"},
        {"♪ Không có bài nào", "♪ Nothing playing"}, {"Music HUD: chỉ hỗ trợ Windows", "Music HUD: Windows only"},
        {"Rực rỡ", "Vivid"}, {"Ấm", "Warm"}, {"Lạnh", "Cool"}, {"Đen trắng", "Black & white"}, {"Sẵn sàng: ", "Ready: "}, {"Bị vô hiệu: ", "Disabled: "}, {"Cỡ khiên: ", "Shield size: "}, {"Cỡ totem: ", "Totem size: "},
        // nhóm và mục trong ClickGUI
        {"Thông tin", "Info"}, {"Trên màn hình", "On screen"}, {"Tiện ích", "Utilities"}, {"Hiệu năng", "Performance"},
        {"Tọa độ", "Coordinates"}, {"Hướng nhìn", "Direction"}, {"Đồng hồ", "Clock"},
        {"Phím bấm", "Keystrokes"}, {"Giáp", "Armor"}, {"Hiệu ứng", "Effects"}, {"Zoom (giữ C)", "Zoom (hold C)"},
        {"Máy yếu", "Low-end PC"}, {"Đồ họa nhẹ", "Light graphics"}, {"Tầm nhìn gần", "Short view distance"},
        {"Tắt VSync", "VSync off"}, {"Tự giảm đồ họa", "Auto lower quality"}, {"Nền menu tĩnh", "Static menu background"},
        {"Tìm tính năng...", "Search features..."}, {"Cài đặt Minecraft", "Minecraft settings"}, {"Dọn RAM", "Clean RAM"},
        {"Ngôn ngữ: Tự động", "Language: Auto"}, {"Ngôn ngữ: Tiếng Việt", "Language: Vietnamese"}, {"Ngôn ngữ: English", "Language: English"},
        {"Chỉnh vị trí", "Edit layout"},
        {"Trạng thái: Bật", "Status: On"},
        {"Trạng thái: Tắt", "Status: Off"},
        {"Cỡ: ", "Size: "},
        {"Đổi màu chữ", "Change text color"},
        {"Bố cục: Ngang", "Layout: Horizontal"},
        {"Bố cục: Dọc", "Layout: Vertical"},
        {"Độ bền: Số + thanh", "Durability: Number + bar"},
        {"Độ bền: Chỉ thanh", "Durability: Bar only"},
        {"Độ bền: Chỉ số", "Durability: Number only"},
        {"Đặt lại mặc định", "Reset to default"},
        {"Khoảng cách: ", "Distance: "},
        {"Xuyên tường: Bật", "Through walls: On"},
        {"Xuyên tường: Tắt", "Through walls: Off"},
        {"Tốc độ: ", "Speed: "},
        {"Độ phóng: ", "Zoom level: "},
        {"Quay lại", "Back"},
        {"Xong", "Done"},
        {"Kéo để di chuyển, lăn chuột để đổi cỡ", "Drag to move, scroll to resize"},
        {"Khiên", "Shield"},
        {"Bản đồ", "World map"},
        {"Mở bản đồ", "Open map"},
        {"Tầm nhìn: ", "Range: "},
        {"Máu", "Health"},
        {"Bật", "On"},
        {"Tắt", "Off"},
        {"Nhấn phím... (Esc: xóa)", "Press a key... (Esc: clear)"},
        {"Chưa gắn", "Unbound"},
        {"Phím: ", "Key: "},
        {"Về vị trí tôi", "Go to me"},
        {"Khiên: Không cầm", "Shield: Not held"},
        {"Khiên: Bị vô hiệu", "Shield: Disabled"},
        {"Khiên: Đang đỡ", "Shield: Blocking"},
        {"Khiên: Sẵn sàng", "Shield: Ready"},
        // ảnh chụp màn hình
        {"Mở thư mục", "Open folder"}, {"Tìm ảnh...", "Search images..."},
        {"Sao chép", "Copy"}, {"Thư mục", "Folder"}, {"Xóa", "Delete"}, {"Đóng", "Close"},
        // tài khoản
        {"Tài khoản", "Account"}, {"Tên mới", "New name"}, {"Thêm", "Add"},
        // skin
        {"Tên skin...", "Skin name..."}, {"Tìm", "Search"}, {"Skin nhân vật", "Character skin"}, {"Chưa có skin", "No skin yet"},
        {"Thêm skin", "Add skin"}, {"Skin của bạn", "Your skins"}, {"Xóa?", "Delete?"}, {"Skin phổ biến", "Popular skins"},
        {"Không tìm thấy skin", "No skins found"}, {"Thử lại", "Retry"}, {"Chọn skin PNG", "Choose skin PNG"},
    };

    /** {English, tiếng Việt}: các nhãn gốc tiếng Anh của màn hình chính. */
    private static final String[][] EN_VI = {
        {"PLAY", "CHƠI"}, {"Multiplayer", "Nhiều người chơi"}, {"Options", "Tùy chọn"}, {"Mods", "Mod"},
        {"Resource Packs", "Gói tài nguyên"}, {"Quit", "Thoát"},
    };

    /** Chuỗi có phần đuôi động: {tiền tố tiếng Việt, tiền tố English}. */
    private static final String[][] PREFIX = {
        {"Hướng ", "Facing "}, {"Ảnh chụp màn hình (", "Screenshots ("},
    };

    private static final Map<String, String> TO_EN = new HashMap<>(), TO_VI = new HashMap<>();
    static {
        for (String[] p : VI_EN) TO_EN.put(p[0], p[1]);
        for (String[] p : EN_VI) TO_VI.put(p[0], p[1]);
    }

    private static Path file() { return FabricLoader.getInstance().getConfigDir().resolve("velix-lang.txt"); }

    public static void load() {
        try {
            String s = Files.readString(file()).trim().toUpperCase(Locale.ROOT);
            mode = Mode.valueOf(s);
        } catch (IOException | IllegalArgumentException ignored) {
            mode = Mode.EN; // mở lần đầu: tiếng Anh
        }
    }

    /** Đổi vòng: Tự động -> Tiếng Việt -> English. */
    public static void cycle() {
        mode = Mode.values()[(mode.ordinal() + 1) % Mode.values().length];
        try { Files.writeString(file(), mode.name()); } catch (IOException ignored) {}
    }

    public static String buttonLabel() {
        return switch (mode) {
            case AUTO -> "Ngôn ngữ: Tự động";
            case VI -> "Ngôn ngữ: Tiếng Việt";
            case EN -> "Ngôn ngữ: English";
        };
    }

    /** true nếu đang hiển thị tiếng Việt. */
    public static boolean vi() {
        if (mode == Mode.VI) return true;
        if (mode == Mode.EN) return false;
        try {
            String l = MinecraftClient.getInstance().getLanguageManager().getLanguage();
            return l != null && l.toLowerCase(Locale.ROOT).startsWith("vi");
        } catch (RuntimeException e) {
            return false;
        }
    }

    /** Đổi một chuỗi giao diện sang ngôn ngữ đang chọn. Chuỗi lạ (tên người chơi, số...) giữ nguyên. */
    public static String tr(String s) {
        if (s == null || s.isEmpty()) return s;
        if (vi()) return TO_VI.getOrDefault(s, s);
        String hit = TO_EN.get(s);
        if (hit != null) return hit;
        for (String[] p : PREFIX) if (s.startsWith(p[0])) return p[1] + s.substring(p[0].length());
        return s;
    }
}
