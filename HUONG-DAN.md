# Velix Menu (Fabric 1.21.11)

Mod client: màn hình chính Velix + đổi tài khoản crack nhanh (đồng bộ với launcher) + thư viện ảnh Picture.

## Tạo jar bằng GitHub
1. GitHub -> New repository (tên tùy ý) -> Create.
2. Add file -> Upload files. Kéo TOÀN BỘ nội dung thư mục velix-menu vào (nhớ cả thư mục `src` và `.github`). Commit.
3. Tab Actions -> chạy xong (xanh) -> mở lần chạy -> mục Artifacts -> tải `velix-client-jar`.
4. Giải nén, lấy file `velix-menu-0.3.2.jar` bỏ vào thư mục mods cùng Fabric API.

## Logo
Bỏ ảnh logo vào `src/main/resources/assets/velix/textures/gui/logo.png` (không có thì hiện chữ VELIX CLIENT).

## Hiệu năng cho máy yếu (mới ở 0.3.0)
Trong game bấm **Shift phải** -> cột **Hiệu năng**:
- **Máy yếu**: bật một lần là bật hết các mục bên dưới. Tắt thì trả lại đúng cài đặt cũ.
- **Đồ họa nhẹ**: hạt Minimal, tắt mây, tắt bóng thực thể, tắt AO, biome blend 0, lá cây đặc, tắt vignette, mưa/tuyết bán kính 3, tắt làm mờ nền menu.
- **Tầm nhìn gần**: render distance 6, simulation distance 5, khoảng cách thực thể 50%.
- **Tắt VSync**.
- **Tự giảm đồ họa**: trong game, 5 giây liền dưới 28 FPS thì tự giảm 1 chunk (tối thiểu 4); 20 giây liền trên 75 FPS thì nâng lại dần, không vượt mức người chơi đã đặt.
- **Nền menu tĩnh**: không nạp video nền (tiết kiệm khoảng 13MB RAM và CPU giải mã ở menu).
- Nút **Dọn RAM**: giải phóng khung hình nền và gọi dọn rác Java, rồi hiện số RAM trước/sau ngay dưới nút. Nút này KHÔNG làm tăng FPS (Java tự dọn rác), chỉ để xem và lấy lại RAM dư. Bật mục **RAM** ở nhóm Thông tin để xem RAM đang dùng trên màn hình.

Cài đặt cũ được lưu ở `config/velix-perf.txt`, danh sách mục đang bật ở `config/velix-modules.txt`.

## Mod nên cài kèm (Fabric 1.21.11, kiểm tra bản trên Modrinth)
Sodium, Lithium, FerriteCore, ModernFix, Entity Culling, ImmediatelyFast.
Nên làm modpack .mrpack thay vì nhét jar của người khác vào jar Velix (vướng giấy phép).

## Cấp RAM / JVM cho launcher
Máy 8GB: `-Xms2G -Xmx3G -XX:+UseG1GC -XX:MaxGCPauseMillis=50`. Cấp quá nhiều RAM làm giật nhiều hơn.

## Song ngữ Việt / English (mới ở 0.3.1)
- Giao diện Velix tự đổi theo ngôn ngữ của game: game để Tiếng Việt thì hiện tiếng Việt, ngôn ngữ khác thì hiện tiếng Anh.
- Muốn ép ngôn ngữ: Shift phải -> bấm nút **Ngôn ngữ** ở dưới cùng, bấm để đổi vòng Tự động / Tiếng Việt / English (lưu ở `config/velix-lang.txt`).
- Tên phím trong Options > Controls cũng có cả hai ngôn ngữ.
- Tìm kiếm trong ClickGUI gõ được cả tiếng Việt lẫn tiếng Anh.
- Muốn sửa hoặc thêm câu dịch: mở `src/main/java/com/velix/client/menu/Lang.java`, bảng `VI_EN` và `EN_VI`.


## Build nhiều bản Minecraft (1.21 – 1.21.11)
File `.github/workflows/main.yml` build cùng một mã nguồn cho từng bản 1.21, 1.21.1 ... 1.21.11 trên GitHub Actions:
- Tự tìm Yarn và Fabric API đúng bản, ghi đè vào `gradle.properties` bằng `-P` (file `gradle.properties` giữ 1.21.11 để bạn build máy mình).
- `fabric.mod.json` lấy phiên bản mod và bản Minecraft từ lúc build (`${version}`, `${mcdep}`).
- Bản nào build được thì có jar `velix-menu-<mod>-mc<bản>.jar`; bản nào lỗi thì bị bỏ, không chặn bản khác.
- Job `release` tự tạo `manifest.json` (có sha1) và đưa jar + manifest lên Release có tag **`mods`**. Launcher Velix đọc đúng manifest này.
- Xem tab **Summary** của lần chạy để biết bản nào build được, bản nào lỗi.

Bản nào lỗi biên dịch nghĩa là code đụng API đã đổi ở bản đó; gửi dòng lỗi để thêm nhánh code riêng cho bản (hoặc nhóm bản) đó.
