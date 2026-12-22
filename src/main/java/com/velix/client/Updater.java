package com.velix.client;

import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import net.fabricmc.loader.api.FabricLoader;

import java.io.File;
import java.io.IOException;
import java.net.URI;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.file.*;
import java.security.MessageDigest;
import java.time.Duration;
import java.util.HexFormat;

/** Tự cập nhật mod từ Release "mods": tải bản mới ở nền, thay file jar khi thoát game. */
final class Updater {
    private static final String MANIFEST = "https://github.com/vq84060-byte/Velix-Client-/releases/download/mods/manifest.json";

    private Updater() {}

    static void start() {
        Thread t = new Thread(() -> {
            try { check(); }
            catch (Exception e) { System.out.println("[Velix] Không kiểm tra được bản cập nhật: " + e); }
        }, "velix-updater");
        t.setDaemon(true);
        t.start();
    }

    private static void check() throws Exception {
        Path jar = FabricLoader.getInstance().getModContainer("velix_menu").orElseThrow().getOrigin().getPaths().get(0).toAbsolutePath();
        if (!Files.isRegularFile(jar) || !jar.toString().endsWith(".jar")) return;
        String mc = FabricLoader.getInstance().getModContainer("minecraft").orElseThrow().getMetadata().getVersion().getFriendlyString();

        HttpClient http = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).connectTimeout(Duration.ofSeconds(10)).build();
        HttpResponse<String> res = http.send(request(MANIFEST), HttpResponse.BodyHandlers.ofString());
        if (res.statusCode() != 200) throw new IOException("HTTP " + res.statusCode());

        for (JsonElement el : JsonParser.parseString(res.body()).getAsJsonObject().getAsJsonArray("builds")) {
            JsonObject b = el.getAsJsonObject();
            if (!b.getAsJsonArray("mc").get(0).getAsString().equals(mc)) continue;
            String sha = b.get("sha1").getAsString();
            if (sha.equalsIgnoreCase(sha1(jar))) return; // đang là bản mới nhất

            Path next = jar.resolveSibling(jar.getFileName() + ".new");
            HttpResponse<Path> dl = http.send(request(b.get("url").getAsString()), HttpResponse.BodyHandlers.ofFile(next));
            if (dl.statusCode() != 200 || !sha.equalsIgnoreCase(sha1(next))) {
                Files.deleteIfExists(next);
                throw new IOException("File tải về bị lỗi");
            }
            Runtime.getRuntime().addShutdownHook(new Thread(() -> install(next, jar)));
            System.out.println("[Velix] Đã tải bản mới, sẽ cài khi thoát game.");
            return;
        }
    }

    private static HttpRequest request(String url) {
        return HttpRequest.newBuilder(URI.create(url)).timeout(Duration.ofMinutes(2)).header("User-Agent", "velix-client").build();
    }

    private static String sha1(Path file) throws Exception {
        return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-1").digest(Files.readAllBytes(file)));
    }

    /** Windows khóa file jar khi game còn chạy, nên nhờ một tiến trình Java nhỏ thay file sau khi game tắt. */
    private static void install(Path next, Path jar) {
        try {
            if (!System.getProperty("os.name").toLowerCase().startsWith("windows")) {
                Files.move(next, jar, StandardCopyOption.REPLACE_EXISTING);
                return;
            }
            Path helper = Files.createTempFile("velix-swap", ".jar");
            Files.copy(next, helper, StandardCopyOption.REPLACE_EXISTING);
            String java = System.getProperty("java.home") + File.separator + "bin" + File.separator + "javaw.exe";
            new ProcessBuilder(java, "-cp", helper.toString(), "com.velix.client.Swap", next.toString(), jar.toString()).start();
        } catch (IOException e) {
            System.out.println("[Velix] Không cài được bản mới: " + e);
        }
    }
}
