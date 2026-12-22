package com.velix.client.menu;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;

/** Tên bài đang phát, đọc từ tiêu đề cửa sổ Spotify (chỉ Windows). */
final class Music {
    private static final boolean WINDOWS = System.getProperty("os.name").toLowerCase().startsWith("windows");
    private static final String SCRIPT = "[Console]::OutputEncoding=[Text.Encoding]::UTF8;"
            + "(Get-Process Spotify -ErrorAction SilentlyContinue | Where-Object {$_.MainWindowTitle} | Select-Object -First 1).MainWindowTitle";
    private static volatile String title = "";
    private static volatile boolean busy;
    private static long last;

    private Music() {}

    static String line() {
        if (!WINDOWS) return "Music HUD: chỉ hỗ trợ Windows";
        long now = System.currentTimeMillis();
        if (!busy && now - last > 5000) {
            last = now;
            busy = true;
            Thread t = new Thread(Music::read, "velix-music");
            t.setDaemon(true);
            t.start();
        }
        // Khi tạm dừng, tiêu đề chỉ còn "Spotify ..."
        return title.isEmpty() || title.startsWith("Spotify") ? "♪ Không có bài nào" : "♪ " + title;
    }

    private static void read() {
        try {
            Process p = new ProcessBuilder("powershell", "-NoProfile", "-NonInteractive", "-Command", SCRIPT).start();
            try (var r = new BufferedReader(new InputStreamReader(p.getInputStream(), StandardCharsets.UTF_8))) {
                String s = r.readLine();
                title = s == null ? "" : s.trim();
            }
        } catch (Exception e) {
            title = "";
        } finally {
            busy = false;
        }
    }
}
