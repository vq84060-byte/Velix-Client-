package com.velix.client.menu;

import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.texture.NativeImage;
import net.minecraft.client.texture.NativeImageBackedTexture;
import net.minecraft.util.Identifier;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.Heightmap;

import java.io.*;
import java.nio.file.*;
import java.util.*;
import java.util.zip.GZIPInputStream;
import java.util.zip.GZIPOutputStream;

/** Ghi lại các chunk đã đi qua thành bản đồ, lưu theo server/thế giới và chiều không gian. */
final class WorldMap {
    private WorldMap() {}

    static final class Region {
        final int x, z;
        final int[] px = new int[256 * 256];
        boolean changed, stale = true;
        NativeImageBackedTexture tex;
        Identifier id;
        Region(int x, int z) { this.x = x; this.z = z; }
    }

    static final Map<Long, Region> REGIONS = new HashMap<>();
    private static String current;
    private static Path dir;
    private static int cursor, ticks, texN;

    private static long key(int x, int z) { return (long) x << 32 | z & 0xFFFFFFFFL; }

    static void tick(MinecraftClient c, boolean on) {
        if (c.world == null || c.player == null) { close(c); return; }
        String server = c.getCurrentServerEntry() != null ? c.getCurrentServerEntry().address
                : c.getServer() != null ? c.getServer().getSaveProperties().getLevelName() : "world";
        String name = (server + "_" + c.world.getRegistryKey().getValue()).replaceAll("[^a-zA-Z0-9._-]", "_");
        if (!name.equals(current)) { close(c); open(name); }
        if (!on) return;
        int r = Math.min(8, c.options.getViewDistance().getValue()), side = r * 2 + 1;
        for (int n = 0; n < 3; n++) {
            cursor = (cursor + 1) % (side * side);
            scan(c, c.player.getChunkPos().x + cursor % side - r, c.player.getChunkPos().z + cursor / side - r);
        }
        if (++ticks % 600 == 0) save();
    }

    private static void scan(MinecraftClient c, int cx, int cz) {
        var world = c.world;
        if (!world.getChunkManager().isChunkLoaded(cx, cz)) return;
        Region reg = REGIONS.computeIfAbsent(key(cx >> 4, cz >> 4), k -> new Region(cx >> 4, cz >> 4));
        boolean cave = world.getDimension().hasCeiling();
        BlockPos.Mutable p = new BlockPos.Mutable();
        for (int x = 0; x < 16; x++) {
            int last = Integer.MIN_VALUE;
            for (int z = 0; z < 16; z++) {
                int wx = cx * 16 + x, wz = cz * 16 + z;
                // Nether có trần: quét từ quanh độ cao người chơi xuống
                int y = cave ? c.player.getBlockY() + 3 : world.getTopY(Heightmap.Type.WORLD_SURFACE, wx, wz) - 1;
                int color = 0;
                for (; y >= world.getBottomY(); y--) {
                    p.set(wx, y, wz);
                    color = world.getBlockState(p).getMapColor(world, p).color;
                    if (color != 0) break;
                }
                int shade = last == Integer.MIN_VALUE || y == last ? 220 : y > last ? 255 : 180;
                last = y;
                if (color == 0) continue;
                int argb = 0xFF000000 | ((color >> 16 & 255) * shade / 255) << 16 | ((color >> 8 & 255) * shade / 255) << 8 | (color & 255) * shade / 255;
                int i = (wz & 255) * 256 + (wx & 255);
                if (reg.px[i] != argb) { reg.px[i] = argb; reg.changed = reg.stale = true; }
            }
        }
    }

    /** Texture của một vùng 256x256 block, chỉ tải lại khi có thay đổi. */
    static Identifier texture(Region r) {
        if (r.tex == null) {
            r.id = Identifier.of("velix", "map/" + (texN++));
            r.tex = new NativeImageBackedTexture(() -> "velix_map", new NativeImage(256, 256, true));
            MinecraftClient.getInstance().getTextureManager().registerTexture(r.id, r.tex);
            r.stale = true;
        }
        if (r.stale) {
            NativeImage img = r.tex.getImage();
            for (int i = 0; i < r.px.length; i++) img.setColorArgb(i & 255, i >> 8, r.px[i]);
            r.tex.upload();
            r.stale = false;
        }
        return r.id;
    }

    private static void open(String name) {
        current = name;
        dir = FabricLoader.getInstance().getConfigDir().resolve("velix-map").resolve(name);
        if (!Files.isDirectory(dir)) return;
        try (var files = Files.newDirectoryStream(dir, "*.gz")) {
            for (Path f : files) {
                try (var in = new DataInputStream(new BufferedInputStream(new GZIPInputStream(Files.newInputStream(f))))) {
                    Region r = new Region(in.readInt(), in.readInt());
                    for (int i = 0; i < r.px.length; i++) r.px[i] = in.readInt();
                    REGIONS.put(key(r.x, r.z), r);
                }
            }
        } catch (IOException ignored) {}
    }

    static void save() {
        if (dir == null) return;
        for (Region r : REGIONS.values()) {
            if (!r.changed) continue;
            try {
                Files.createDirectories(dir);
                try (var out = new DataOutputStream(new BufferedOutputStream(new GZIPOutputStream(Files.newOutputStream(dir.resolve(r.x + "_" + r.z + ".gz")))))) {
                    out.writeInt(r.x);
                    out.writeInt(r.z);
                    for (int v : r.px) out.writeInt(v);
                }
                r.changed = false;
            } catch (IOException ignored) {}
        }
    }

    private static void close(MinecraftClient c) {
        if (current == null) return;
        save();
        for (Region r : REGIONS.values()) if (r.tex != null) c.getTextureManager().destroyTexture(r.id);
        REGIONS.clear();
        current = null;
        dir = null;
    }
}
