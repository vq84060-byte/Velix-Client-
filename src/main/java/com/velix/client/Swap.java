package com.velix.client;

import java.io.IOException;
import java.nio.file.*;

/** Chạy riêng sau khi game tắt: thay jar cũ bằng jar mới. Không được dùng class của Minecraft. */
public final class Swap {
    public static void main(String[] args) throws InterruptedException {
        Path next = Path.of(args[0]), jar = Path.of(args[1]);
        for (int i = 0; i < 120; i++) {
            try {
                Files.move(next, jar, StandardCopyOption.REPLACE_EXISTING);
                return;
            } catch (IOException e) {
                Thread.sleep(500);
            }
        }
    }
}
