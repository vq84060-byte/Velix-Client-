package com.velix.client.menu;

import com.google.gson.*;
import com.velix.client.mixin.MinecraftClientAccessor;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.session.Session;

import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;

/** Danh sách tài khoản crack dùng chung với launcher Velix (state.json). */
public final class AccountStore {
    private AccountStore() {}

    public record Acc(String name, String type) {}

    private static Path file() {
        String base = System.getenv("APPDATA");
        Path root = base != null ? Paths.get(base) : Paths.get(System.getProperty("user.home"), ".local", "share");
        return root.resolve("com.velix.client").resolve("state.json");
    }

    private static JsonObject load() {
        try {
            Path f = file();
            if (Files.exists(f)) {
                JsonElement e = JsonParser.parseString(Files.readString(f, StandardCharsets.UTF_8));
                if (e.isJsonObject()) return e.getAsJsonObject();
            }
        } catch (Exception ignored) {}
        JsonObject o = new JsonObject();
        o.addProperty("v", 1);
        o.add("A", new JsonArray());
        return o;
    }

    private static void save(JsonObject o) {
        try {
            Path f = file();
            Files.createDirectories(f.getParent());
            Path tmp = f.resolveSibling("state.tmp");
            Files.writeString(tmp, new Gson().toJson(o), StandardCharsets.UTF_8);
            Files.move(tmp, f, StandardCopyOption.REPLACE_EXISTING);
        } catch (Exception ignored) {}
    }

    private static JsonArray arr(JsonObject o) {
        if (!o.has("A") || !o.get("A").isJsonArray()) o.add("A", new JsonArray());
        return o.getAsJsonArray("A");
    }

    public static List<Acc> list() {
        List<Acc> out = new ArrayList<>();
        for (JsonElement e : arr(load())) {
            JsonObject a = e.getAsJsonObject();
            out.add(new Acc(a.get("n").getAsString(), a.has("t") ? a.get("t").getAsString() : "Offline"));
        }
        return out;
    }

    public static int currentIndex() {
        JsonObject o = load();
        int c = o.has("cur") ? o.get("cur").getAsInt() : 0;
        return c >= 0 && c < arr(o).size() ? c : 0;
    }

    /** Tên đúng như launcher đang chọn; chưa có thì lấy tên session hiện tại. */
    public static String currentName() {
        List<Acc> l = list();
        return l.isEmpty() ? MinecraftClient.getInstance().getSession().getUsername() : l.get(currentIndex()).name();
    }

    public static void select(int index) {
        JsonObject o = load();
        if (index < 0 || index >= arr(o).size()) return;
        o.addProperty("cur", index);
        save(o);
        applySession(arr(o).get(index).getAsJsonObject().get("n").getAsString());
    }

    public static boolean add(String name) {
        name = name.trim();
        if (!name.matches("[A-Za-z0-9_]{3,16}")) return false;
        JsonObject o = load();
        for (JsonElement e : arr(o)) if (e.getAsJsonObject().get("n").getAsString().equalsIgnoreCase(name)) return false;
        JsonObject a = new JsonObject();
        a.addProperty("n", name);
        a.addProperty("t", "Offline");
        JsonArray s = new JsonArray();
        Random r = new Random();
        s.add(String.format("#%06x", 0x777777 + r.nextInt(0x888888)));
        s.add(String.format("#%06x", r.nextInt(0x666666)));
        s.add(String.format("#%06x", r.nextInt(0xffffff)));
        a.add("s", s);
        a.add("u", JsonNull.INSTANCE);
        a.add("skin", JsonNull.INSTANCE);
        arr(o).add(a);
        if (!o.has("nid")) o.addProperty("nid", 1);
        save(o);
        return true;
    }

    public static void remove(int index) {
        JsonObject o = load();
        JsonArray a = arr(o);
        if (index < 0 || index >= a.size()) return;
        int cur = o.has("cur") ? o.get("cur").getAsInt() : 0;
        a.remove(index);
        if (index < cur) cur--;
        if (cur >= a.size()) cur = 0;
        o.addProperty("cur", cur);
        save(o);
    }


    /** PNG skin 64x64 của tài khoản (launcher lưu dạng data URL trong state.json), hoặc null. */
    public static byte[] skinPng(int index) {
        try {
            JsonArray a = arr(load());
            if (index < 0 || index >= a.size()) return null;
            JsonObject o = a.get(index).getAsJsonObject();
            if (!o.has("skin") || o.get("skin").isJsonNull()) return null;
            String d = o.get("skin").getAsString();
            int i = d.indexOf(',');
            return Base64.getDecoder().decode(i >= 0 ? d.substring(i + 1) : d);
        } catch (Exception e) { return null; }
    }

    /** true nếu tay slim (kiểu "slim"), ngược lại classic. */
    public static boolean slim(int index) {
        try {
            JsonArray a = arr(load());
            JsonObject o = a.get(index).getAsJsonObject();
            return o.has("m") && !o.get("m").isJsonNull() && "slim".equals(o.get("m").getAsString());
        } catch (Exception e) { return false; }
    }

    private static void applySession(String name) {
        UUID id = UUID.nameUUIDFromBytes(("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8));
        Session s = new Session(name, id, "0", Optional.empty(), Optional.empty());
        ((MinecraftClientAccessor) MinecraftClient.getInstance()).velix$setSession(s);
    }

    public static void setSkin(int index, byte[] png) {
        JsonObject o = load();
        if (index < 0 || index >= arr(o).size()) return;
        arr(o).get(index).getAsJsonObject().addProperty("skin", "data:image/png;base64," + Base64.getEncoder().encodeToString(png));
        save(o);
    }

    public static void setSlim(int index, boolean slim) {
        JsonObject o = load();
        if (index < 0 || index >= arr(o).size()) return;
        arr(o).get(index).getAsJsonObject().addProperty("m", slim ? "slim" : "classic");
        save(o);
    }

    public static void removeSkin(byte[] png) {
        JsonObject o = load();
        for (int i = 0; i < arr(o).size(); i++)
            if (Arrays.equals(skinPng(i), png)) arr(o).get(i).getAsJsonObject().add("skin", JsonNull.INSTANCE);
        save(o);
    }
}
