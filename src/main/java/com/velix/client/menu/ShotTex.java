package com.velix.client.menu;

import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;

import java.io.InputStream;
import java.nio.file.*;
import java.util.*;

/** Nạp ảnh theo yêu cầu, giữ tối đa MAX ảnh trong bộ nhớ. */
final class ShotTex {
    static final int MAX = 24;
    record Tex(Identifier id, int w, int h) {}

    private final Map<Path, Tex> cache = new LinkedHashMap<>(16, 0.75f, true);
    private final Set<Path> bad = new HashSet<>();
    private int n;

    Tex get(Path p) {
        Tex t = cache.get(p);
        if (t != null || bad.contains(p)) return t;
        try (InputStream in = Files.newInputStream(p)) {
            NativeImage img = NativeImage.read(in);
            Identifier id = Identifier.of("velix", "shot/" + (n++));
            MinecraftClient.getInstance().getTextureManager().registerTexture(id, new NativeImageBackedTexture(() -> "velix_shot", img));
            t = new Tex(id, img.getWidth(), img.getHeight());
            cache.put(p, t);
            if (cache.size() > MAX) {
                Iterator<Map.Entry<Path, Tex>> it = cache.entrySet().iterator();
                Map.Entry<Path, Tex> old = it.next();
                MinecraftClient.getInstance().getTextureManager().destroyTexture(old.getValue().id());
                it.remove();
            }
        } catch (Exception e) { bad.add(p); }
        return t;
    }

    void drop(Path p) {
        Tex t = cache.remove(p);
        if (t != null) MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id());
    }

    void close() {
        cache.values().forEach(t -> MinecraftClient.getInstance().getTextureManager().destroyTexture(t.id()));
        cache.clear();
    }
}
