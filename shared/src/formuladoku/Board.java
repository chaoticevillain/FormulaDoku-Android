package formuladoku;

import static formuladoku.Ink.*;
import static formuladoku.Layout.*;
import static formuladoku.Play.*;

final class Board {
    static final int PAPER = 0xfff5f7fb, WHITE = 0xffffffff, BLUE = 0xff295ec7,
            TEXT = 0xff282f3a, ICON = 0xff505969, MUTED = 0xff707a8b, FAINT = 0xffa4acba,
            PALE = 0xffeaf1ff, ERROR = 0xffc33e55;
    private static final int GRID = 0xffb5becc, MAJOR = 0xff747f90;

    static String time(long millis) {
        long seconds = millis / 1000;
        long min = seconds / 60;
        return (min < 10 ? "0" : "") + min + ":" + (seconds % 60 < 10 ? "0" : "") + (seconds % 60);
    }

    static void draw(Ink p, Play ui, int w, int h) {
        Layout l = ui.layout;
        p.setTransform(0, 0, 1);
        p.fill(0, 0, w, h, 0, PAPER);
        p.setTransform(l.dx, l.dy, l.scale);
        header(p, ui);
        boolean conceal = ui.page != Page.GAME && ui.page != Page.WON;
        grid(p, ui, conceal);
        if (!conceal) {
            keys(p, ui);
            undo(p, ui);
            if (ui.preview && ui.formula(ui.pressed) != null) preview(p, ui);
        }
    }

    private static void header(Ink p, Play ui) {
        Layout l = ui.layout;
        Game g = ui.game;
        float top = l.menuY;
        float x = l.bx + 21;
        if (active(ui, BACK)) p.dot(x, top, 24, 0x182b61bb);
        arrow(p, x, top, 1, ICON);
        ui.target(BACK, 0, top - 31, 180, 62);
        p.text("Серия", x + 32, top + 7, 21, MEDIUM, 1, TEXT);
        p.text("" + g.streak, x + 40 + p.measure("Серия", 21, MEDIUM), top + 7, 21, BOLD, 1, BLUE);

        float gearX = l.width - x;
        if (active(ui, GEAR)) p.dot(gearX, top, 25, 0x182b61bb);
        gear(p, gearX, top, active(ui, GEAR) ? BLUE : ICON);
        ui.target(GEAR, gearX - 32, top - 32, 64, 64);

        float mid = l.bx + BOARD / 2;
        float scoreX = l.wide ? l.undoX : mid;
        float scoreY = l.wide ? l.keyY - 79 : l.by - 57;
        p.center("Счёт: " + g.score(), scoreX, scoreY, l.wide ? 29 : 24, BOLD, BLUE);
        float y = l.by - (l.wide ? 40 : 22);
        p.center(LEVEL[g.level], l.wide ? scoreX : mid, l.wide ? scoreY + 36 : y, 17, REGULAR, MUTED);
        float timer = l.bx + BOARD - 14;
        String t = time(g.elapsed);
        int color = active(ui, PAUSE) ? BLUE : MUTED;
        p.text(t, timer - 22 - p.measure(t, 17, REGULAR), y + 6, 17, REGULAR, 1, color);
        p.outline(timer - 10.5f, y - 10.5f, 21, 21, 10.5f, 1.8f, color);
        p.line(timer - 3, y - 3.5f, timer - 3, y + 3.5f, 2, color);
        p.line(timer + 3, y - 3.5f, timer + 3, y + 3.5f, 2, color);
        ui.target(PAUSE, timer - 92, y - 27, 115, l.by - y + 27);
    }

    static boolean active(Play ui, int id) { return ui.pressed == id || ui.hover == id; }

    private static void gear(Ink p, float cx, float cy, int color) {
        // Eight teeth with a flat tip and rounded joins, independent of symbol fonts.
        float x = 0, y = 0;
        for (int i = 0; i <= 32; i++) {
            double angle = Math.PI / 4 * (i / 4) + (i % 4 == 0 ? -.24 :
                    i % 4 == 1 ? -.128 : i % 4 == 2 ? .128 : .24);
            float radius = i % 4 == 0 || i % 4 == 3 ? 12.2f : 16;
            float nx = cx + radius * (float)Math.cos(angle);
            float ny = cy + radius * (float)Math.sin(angle);
            if (i > 0) p.line(x, y, nx, ny, 2.3f, color);
            x = nx;
            y = ny;
        }
        p.outline(cx - 5.2f, cy - 5.2f, 10.4f, 10.4f, 5.2f, 2.3f, color);
    }

    static void arrow(Ink p, float x, float y, float s, int color) {
        p.line(x - s*13, y, x + s*13, y, 2.5f*s, color);
        p.line(x - s*13, y, x - s*3, y - s*10, 2.5f*s, color);
        p.line(x - s*13, y, x - s*3, y + s*10, 2.5f*s, color);
    }

    private static void grid(Ink p, Play ui, boolean conceal) {
        Game g = ui.game;
        Layout l = ui.layout;
        float x = l.bx, y = l.by;
        int s = g.selected, row = s / 9, col = s % 9;
        float blockX = x + col / 3 * CELL * 3, blockY = y + row / 3 * CELL * 3;
        p.fill(x, y, BOARD, BOARD, 0, WHITE);
        if (!conceal) {
            if (g.peers) {
                p.fill(blockX, blockY, CELL*3, CELL*3, 0, 0xfff7faff);
                p.fill(x, y + row*CELL, BOARD, CELL, 0, 0xffedf1f8);
                p.fill(x + col*CELL, y, CELL, BOARD, 0, 0xffedf1f8);
            }
            for (int i = 0; i < 81; i++) {
                float cx = l.cellX(i), cy = l.cellY(i);
                boolean error = ui.wrong > 0 && s == i;
                int fill = 0;
                if (g.highlight && g.digits[s] != 0 && g.digits[s] == g.digits[i]) fill = 0xffa4c5ff;
                if (active(ui, i)) fill = 0xffdce9ff;
                if (s == i) fill = error ? 0xffffe0e5 : ui.flashUntil > 0 ? 0xffbce9dd : 0xffc7dcff;
                if (fill != 0) p.fill(cx - CELL/2, cy - CELL/2, CELL, CELL, 0, fill);
                if (error) {
                    float shift = Math.max(0, ui.wrongUntil - ui.now - 460) / 390f;
                    cx += 3.1f * shift * (float)Math.sin(shift * 19);
                    MathFace.draw(p, g.onKey(ui.wrong), cx, cy, CELL*.84f, CELL*.83f, ERROR);
                } else if (g.faces[i] != null) {
                    MathFace.draw(p, g.faces[i], cx, cy, CELL*.84f, CELL*.83f,
                            g.puzzle.givens[i] == 0 ? BLUE : TEXT);
                }
            }
        }
        for (int i = 0; i <= 9; i++) {
            float stroke = i % 3 == 0 ? 2.45f : 1.12f;
            int color = i % 3 == 0 ? MAJOR : GRID;
            p.fill(x + i*CELL - stroke/2, y, stroke, BOARD, 0, color);
            p.fill(x, y + i*CELL - stroke/2, BOARD, stroke, 0, color);
        }
        if (!conceal) {
            if (g.peers) p.outline(blockX + 1.3f, blockY + 1.3f, 3*CELL - 2.6f, 3*CELL - 2.6f,
                    5, 2.2f, BLUE);
            p.outline(l.cellX(s) - CELL/2 + 1.2f, l.cellY(s) - CELL/2 + 1.2f, CELL - 2.4f, CELL - 2.4f,
                    3, 2.6f, ui.wrong > 0 ? ERROR : BLUE);
        }
    }

    static void shadow(Ink p, float x, float y, float w, float h, float radius) {
        for (int i = 1; i <= 5; i++) {
            p.fill(x - i*.8f, y + 3 - i*.55f, w + i*1.6f, h + i*1.35f, radius + i*.8f, 0x0722375e);
        }
    }

    private static void keys(Ink p, Play ui) {
        Layout l = ui.layout;
        Game g = ui.game;
        for (int k = 0; k < 9; k++) {
            int id = k + KEY, d = g.keys[k], count = g.remaining(d);
            float cx = l.keyCenterX(k), cy = l.keyCenterY(k);
            float width = l.keyWidth - (l.large ? 10 : 6);
            float height = l.keyHeight - (l.large ? 9 : 0);
            float x = cx - width/2, y = cy - height/2;
            boolean wrong = ui.wrong == d;
            if (count == 0) {
                p.fill(x, y, width, height, 11, 0xffe9eef6);
                check(p, cx, cy, 1, 0xff849ac0);
                continue;
            }
            ui.target(id, cx - l.keyWidth/2, cy - l.keyHeight/2, l.keyWidth, l.keyHeight);
            if (ui.pressed != id) shadow(p, x, y, width, height, 11);
            p.fill(x, y, width, height, 11, wrong ? 0xffffe6eb : active(ui, id) ? PALE : WHITE);
            if (active(ui, id) || wrong) p.outline(x, y, width, height, 11, 1.7f, wrong ? ERROR : BLUE);
            float mathY = cy;
            float mathW = width - 6, mathH = Math.min(height - 8, 56);
            if (g.counters) {
                if (l.large && !l.wide) {
                    mathY = cy;
                    mathW = width * .59f;
                    cx -= 9;
                    p.center("" + count, x + width - 17, cy, 17, MEDIUM, MUTED);
                } else {
                    mathH = Math.min(height - 28, 57);
                    mathY = cy - 10;
                    p.center("" + count, cx, y + height - 14, 15, REGULAR, ICON);
                }
            }
            MathFace.draw(p, g.onKey(d), cx, mathY, mathW, mathH, wrong ? ERROR : BLUE);
        }
    }

    static void check(Ink p, float cx, float cy, float scale, int color) {
        p.line(cx - 8*scale, cy, cx - 2*scale, cy + 6*scale, 2.6f*scale, color);
        p.line(cx - 2*scale, cy + 6*scale, cx + 9*scale, cy - 6*scale, 2.6f*scale, color);
    }

    private static void undo(Ink p, Play ui) {
        Layout l = ui.layout;
        float cx = l.undoX, cy = l.undoY;
        if (ui.hintUntil > 0) {
            p.center("Выберите пустую клетку", cx, cy, 17, MEDIUM, BLUE);
            return;
        }
        boolean enabled = ui.game.moves > 0;
        int color = !enabled ? 0xff939eaf : active(ui, UNDO) ? BLUE : ICON;
        float tap = l.wide ? 29 : Math.min(30, (l.keyY - l.by - BOARD) / 2);
        if (enabled) ui.target(UNDO, cx - 80, cy - tap, 160, tap * 2);
        boolean stack = !l.wide && l.keyY - (l.by + BOARD) >= 88;
        float x = stack ? cx : cx - 43, y = stack ? cy - 12 : cy;
        float r = stack ? 13 : 10;
        float ax = x - .78f*r, ay = y - .63f*r;
        p.line(ax, ay - 7, ax, ay, 2.5f, color);
        p.line(ax, ay, ax + 7, ay, 2.5f, color);
        for (int i = 1; i <= 32; i++) {
            double a = -2.46 + i * 5.52 / 32;
            float nx = x + r*(float)Math.cos(a), ny = y + r*(float)Math.sin(a);
            p.line(ax, ay, nx, ny, 2.35f, color);
            ax = nx; ay = ny;
        }
        p.center("Отменить", stack ? cx : cx + 18, stack ? cy + 17 : cy, stack ? 15 : 17, MEDIUM, color);
    }

    private static void preview(Ink p, Play ui) {
        Layout l = ui.layout;
        int i = ui.pressed;
        float x = i < KEY ? l.cellX(i) : l.keyCenterX(i - KEY);
        float y = i < KEY ? l.cellY(i) : l.keyCenterY(i - KEY);
        x = Math.max(84, Math.min(l.width - 84, x));
        y = y < 130 ? y + 103 : y - 106;
        shadow(p, x - 74, y - 47, 148, 94, 15);
        p.fill(x - 74, y - 47, 148, 94, 15, WHITE);
        p.outline(x - 74, y - 47, 148, 94, 15, 2, BLUE);
        MathFace.draw(p, ui.formula(i), x, y, 124, 76, BLUE);
    }
}
