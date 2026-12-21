package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;

import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import java.util.stream.Stream;

final class ShotUtil {
    private ShotUtil() {}

    static Path dir() { return MinecraftClient.getInstance().runDirectory.toPath().resolve("screenshots"); }

    /** Ảnh chụp bằng F2, mới nhất trước. */
    static List<Path> list() {
        try (Stream<Path> s = Files.list(dir())) {
            List<Path> l = new ArrayList<>(s.filter(p -> p.getFileName().toString().toLowerCase().endsWith(".png")).toList());
            l.sort(Comparator.comparingLong((Path p) -> p.toFile().lastModified()).reversed());
            return l;
        } catch (IOException e) { return new ArrayList<>(); }
    }

    static String label(Path p) {
        String n = p.getFileName().toString().replace(".png", "");
        int i = n.lastIndexOf('_');
        return i > 0 ? n.substring(0, i).replace('_', ' ') + " " + n.substring(i + 1).replace('.', ':') : n;
    }

    private static boolean win() { return System.getProperty("os.name").toLowerCase().contains("win"); }

    static void open(Path dir) {
        try {
            Files.createDirectories(dir);
            String os = System.getProperty("os.name").toLowerCase();
            String cmd = win() ? "explorer.exe" : os.contains("mac") ? "open" : "xdg-open";
            new ProcessBuilder(cmd, dir.toAbsolutePath().toString()).start();
        } catch (IOException ignored) {}
    }

    static void openFolder() {
        try {
            Files.createDirectories(dir());
            String os = System.getProperty("os.name").toLowerCase();
            String cmd = win() ? "explorer.exe" : os.contains("mac") ? "open" : "xdg-open";
            new ProcessBuilder(cmd, dir().toAbsolutePath().toString()).start();
        } catch (IOException ignored) {}
    }

    /** Mở thư mục và chọn đúng file (Windows). */
    static void reveal(Path file) {
        try {
            if (win()) new ProcessBuilder("explorer.exe", "/select,", file.toAbsolutePath().toString()).start();
            else openFolder();
        } catch (IOException e) { openFolder(); }
    }

    /** Chép ảnh vào clipboard (Windows, PowerShell STA). */
    static void copy(Path file) {
        if (!win()) return;
        String ps = "Add-Type -AssemblyName System.Windows.Forms,System.Drawing;" +
                "$i=[System.Drawing.Image]::FromFile('" + file.toAbsolutePath().toString().replace("'", "''") + "');" +
                "[System.Windows.Forms.Clipboard]::SetImage($i);$i.Dispose()";
        try { new ProcessBuilder("powershell", "-NoProfile", "-Sta", "-WindowStyle", "Hidden", "-Command", ps).start(); }
        catch (IOException ignored) {}
    }
}
