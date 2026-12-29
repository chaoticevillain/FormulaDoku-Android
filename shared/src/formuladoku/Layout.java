package formuladoku;

/** Portrait keeps the keypad below the board. Wide windows move it to the right. */
final class Layout {
    static final float BOARD = 522, CELL = BOARD / 9;
    final float scale, dx, dy, width, height, bx, by, menuY, undoX, undoY;
    final float keyX, keyY, keyWidth, keyHeight;
    final boolean wide, large;
    final int columns;

    Layout(float w, float h, boolean largeKeys) {
        wide = w / h > 1.18f;
        large = largeKeys || wide;
        columns = large ? 3 : 9;
        if (wide) {
            width = 892;
            height = 632;
            scale = Math.min(w / width, h / height);
            bx = 24;
            by = 86;
            menuY = 44;
            keyX = 582;
            keyY = 194;
            keyWidth = 94;
            keyHeight = 99;
            undoX = keyX + keyWidth * 1.5f;
            undoY = 553;
        } else {
            width = 552;
            float minHeight = large ? 925 : 792;
            scale = Math.min(w / width, h / minHeight);
            height = Math.min(h / scale, large ? 1100 : 1055);
            float extra = height - minHeight;
            bx = 15;
            menuY = 34 + extra * .075f;
            by = 137 + extra * .47f;
            keyWidth = BOARD / columns;
            keyHeight = large ? 63 + extra * .05f : 71 + extra * .085f;
            keyX = bx;
            keyY = height - (large ? 3 : 1) * keyHeight - 15 - extra * .125f;
            undoX = width / 2;
            undoY = (by + BOARD + keyY) / 2;
        }
        dx = (w - width * scale) / 2;
        dy = (h - height * scale) / 2;
    }

    float cellX(int i) { return bx + (i % 9 + .5f) * CELL; }
    float cellY(int i) { return by + (i / 9 + .5f) * CELL; }
    float keyCenterX(int k) { return keyX + (k % columns + .5f) * keyWidth; }
    float keyCenterY(int k) { return keyY + (k / columns + .5f) * keyHeight; }
}
