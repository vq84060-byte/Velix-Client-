#!/usr/bin/env python3
"""Chuyển mã nguồn (viết cho Minecraft 1.21.9+) sang API của 1.21.6 - 1.21.8.

Chỉ chạy trong CI trước khi build các bản cũ; kho mã vẫn giữ nguyên kiểu mới.
Khác biệt xử lý:
  - Click / KeyInput / CharInput (1.21.9) -> tham số rời của 1.21.8 (qua lớp tương thích com.velix.client.compat)
  - KeyBinding.Category.MISC -> chuỗi "key.categories.misc"
  - StyleSpriteSource.Font -> Identifier (Style.withFont)
  - new Session(...) cần thêm AccountType
Mỗi thay thế đều assert, nên nếu mã nguồn đổi mà script không khớp thì build báo lỗi rõ ràng.
"""
import pathlib, sys

ROOT = pathlib.Path(sys.argv[1] if len(sys.argv) > 1 else ".") / "src/main/java/com/velix/client"
MENU = ROOT / "menu"

def edit(path, pairs):
    s = path.read_text(encoding="utf-8")
    for old, new in pairs:
        assert old in s, f"{path.name}: không thấy đoạn cần thay:\n{old}"
        s = s.replace(old, new)
    path.write_text(s, encoding="utf-8")

IMP_CLICK = "import net.minecraft.client.gui.Click;"
IMP_CHAR = "import net.minecraft.client.input.CharInput;"
IMP_KEY = "import net.minecraft.client.input.KeyInput;"
NEW_CLICK = "import com.velix.client.compat.Click;"
NEW_CHAR = "import com.velix.client.compat.CharInput;"
NEW_KEY = "import com.velix.client.compat.KeyInput;"

# ---- lớp tương thích
compat = ROOT / "compat"
compat.mkdir(exist_ok=True)
(compat / "Click.java").write_text(
    "package com.velix.client.compat;\n\n/** Thay cho net.minecraft.client.gui.Click (chỉ có từ 1.21.9). */\n"
    "public record Click(double x, double y, int button) {}\n", encoding="utf-8")
(compat / "KeyInput.java").write_text(
    "package com.velix.client.compat;\n\n/** Thay cho net.minecraft.client.input.KeyInput (chỉ có từ 1.21.9). */\n"
    "public record KeyInput(int key, int scancode, int modifiers) {}\n", encoding="utf-8")
(compat / "CharInput.java").write_text(
    "package com.velix.client.compat;\n\n/** Thay cho net.minecraft.client.input.CharInput (chỉ có từ 1.21.9). */\n"
    "public record CharInput(char ch, int modifiers) {}\n", encoding="utf-8")

def mouse_clicked_override(sig_prefix):
    """Chữ ký mouseClicked kiểu cũ + hàm trung gian nhận Click."""
    return (
        "@Override public boolean mouseClicked(double velix_x, double velix_y, int velix_b) {\n"
        "        return velix$mouseClicked(new Click(velix_x, velix_y, velix_b), false);\n"
        "    }\n"
        "    private boolean velix$mouseClicked(Click e, boolean dbl) {"
    )

def key_pressed_override(one_line_body=None):
    head = (
        "@Override public boolean keyPressed(int velix_k, int velix_s, int velix_m) {\n"
        "        return velix$keyPressed(new KeyInput(velix_k, velix_s, velix_m));\n"
        "    }\n"
        "    private boolean velix$keyPressed(KeyInput e)"
    )
    return head

# ---- UI.java
edit(MENU / "UI.java", [
    ("import net.minecraft.text.StyleSpriteSource;\n", ""),
    ('new StyleSpriteSource.Font(Identifier.of("velix", "ui" + k))', 'Identifier.of("velix", "ui" + k)'),
])

# ---- AccountStore.java
edit(MENU / "AccountStore.java", [
    ('new Session(name, id, "0", Optional.empty(), Optional.empty())',
     'new Session(name, id, "0", Optional.empty(), Optional.empty(), Session.AccountType.LEGACY)'),
])

# ---- AccountDropdown.java (không @Override: giữ chữ ký, đổi import và lời gọi widget)
edit(MENU / "AccountDropdown.java", [
    (IMP_CLICK, NEW_CLICK), (IMP_CHAR, NEW_CHAR), (IMP_KEY, NEW_KEY),
    ("if (input.mouseClicked(e, dbl))", "if (input.mouseClicked(e.x(), e.y(), e.button()))"),
    ("return input.keyPressed(e);", "return input.keyPressed(e.key(), e.scancode(), e.modifiers());"),
    ("input.charTyped(e); }", "input.charTyped(e.ch(), e.modifiers()); }"),
])

# ---- VelixTitleScreen.java
edit(MENU / "VelixTitleScreen.java", [
    (IMP_CLICK, NEW_CLICK), (IMP_CHAR, NEW_CHAR), (IMP_KEY, NEW_KEY),
    ("@Override public boolean mouseClicked(Click e, boolean dbl) {", mouse_clicked_override("")),
    ("return super.mouseClicked(e, dbl);", "return super.mouseClicked(e.x(), e.y(), e.button());"),
    ("@Override public boolean keyPressed(KeyInput e) { return acc.keyPressed(e) || super.keyPressed(e); }",
     key_pressed_override() + " { return acc.keyPressed(e) || super.keyPressed(e.key(), e.scancode(), e.modifiers()); }"),
    ("@Override public boolean charTyped(CharInput e) { return acc.charTyped(e) || super.charTyped(e); }",
     "@Override public boolean charTyped(char velix_c, int velix_m) {\n"
     "        CharInput e = new CharInput(velix_c, velix_m);\n"
     "        return acc.charTyped(e) || super.charTyped(velix_c, velix_m);\n"
     "    }"),
])

# ---- ScreenshotViewScreen.java
edit(MENU / "ScreenshotViewScreen.java", [
    (IMP_CLICK, NEW_CLICK),
    ("@Override public boolean mouseClicked(Click e, boolean dbl) {", mouse_clicked_override("")),
    ("return super.mouseClicked(e, dbl);", "return super.mouseClicked(e.x(), e.y(), e.button());"),
])

# ---- ScreenshotsScreen.java
edit(MENU / "ScreenshotsScreen.java", [
    (IMP_CLICK, NEW_CLICK),
    ("@Override public boolean mouseClicked(Click e, boolean dbl) {", mouse_clicked_override("")),
    ("if (super.mouseClicked(e, dbl)) return true;", "if (super.mouseClicked(e.x(), e.y(), e.button())) return true;"),
])

# ---- InGameMenu.java
edit(MENU / "InGameMenu.java", [
    (IMP_CLICK, NEW_CLICK), (IMP_KEY, NEW_KEY),
    ('KeyBinding.Category.MISC', '"key.categories.misc"'),
    ("@Override public boolean mouseClicked(Click e, boolean dbl) {", mouse_clicked_override("")),
    ("@Override public boolean keyPressed(KeyInput e) {", key_pressed_override() + " {"),
    ("menuKey.matchesKey(e)", "menuKey.matchesKey(e.key(), e.scancode())"),
    ("return super.keyPressed(e);", "return super.keyPressed(e.key(), e.scancode(), e.modifiers());"),
])

# ---- VScreen.java
edit(MENU / "VScreen.java", [
    (IMP_CLICK, NEW_CLICK),
    ("@Override public boolean mouseClicked(Click e, boolean dbl) { return click(e.x(), e.y(), e.button()); }",
     "@Override public boolean mouseClicked(double velix_x, double velix_y, int velix_b) { return click(velix_x, velix_y, velix_b); }"),
])

# ---- SkinScreen.java
edit(MENU / "SkinScreen.java", [
    (IMP_CLICK, NEW_CLICK), (IMP_KEY, NEW_KEY),
    ("@Override public boolean keyPressed(KeyInput e) {", key_pressed_override() + " {"),
    ("return super.keyPressed(e);", "return super.keyPressed(e.key(), e.scancode(), e.modifiers());"),
    ("@Override public boolean mouseClicked(Click e, boolean dbl) {", mouse_clicked_override("")),
    ("@Override public boolean mouseReleased(Click e) { turning = false; return true; }",
     "@Override public boolean mouseReleased(double velix_x, double velix_y, int velix_b) { turning = false; return true; }"),
])

# ---- ClickGui.java
edit(MENU / "ClickGui.java", [
    (IMP_CLICK, NEW_CLICK), (IMP_KEY, NEW_KEY),
    ("@Override public boolean mouseClicked(Click e, boolean dbl) {", mouse_clicked_override("")),
    ("if (super.mouseClicked(e, dbl)) return true;", "if (super.mouseClicked(e.x(), e.y(), e.button())) return true;"),
    ("@Override public boolean mouseDragged(Click e, double ox, double oy) {",
     "@Override public boolean mouseDragged(double velix_x, double velix_y, int velix_b, double ox, double oy) {\n"
     "        Click e = new Click(velix_x, velix_y, velix_b);"),
    ("return super.mouseDragged(e, ox, oy);", "return super.mouseDragged(velix_x, velix_y, velix_b, ox, oy);"),
    ("@Override public boolean mouseReleased(Click e) {",
     "@Override public boolean mouseReleased(double velix_x, double velix_y, int velix_b) {"),
    ("return super.mouseReleased(e);", "return super.mouseReleased(velix_x, velix_y, velix_b);"),
    ("@Override public boolean keyPressed(KeyInput e) {", key_pressed_override() + " {"),
    ("return super.keyPressed(e);", "return super.keyPressed(e.key(), e.scancode(), e.modifiers());"),
])

# ---- TabListMixin.java (GameProfile cũ dùng getId)
edit(ROOT / "mixin" / "TabListMixin.java", [("getProfile().id()", "getProfile().getId()")])

print("Đã chuyển mã nguồn sang API 1.21.6 - 1.21.8")
