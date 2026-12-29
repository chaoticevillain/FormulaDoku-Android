package formuladoku;

import static formuladoku.Board.*;
import static formuladoku.Ink.*;
import static formuladoku.Play.*;

/** The game clock is stopped on every page drawn here. */
final class Dialogs {
    private static final String[] OPTIONS_TEXT = {
        "Строка, столбец и блок", "Равные значения", "Остаток на кнопках", "Крупные кнопки"
    };
    private final Ink p;
    private final Play ui;
    private final float mid, top;
    private static final float WIDTH = 448;

    static void draw(Ink p, Play ui, int w, int h) {
        Layout l = ui.layout;
        p.setTransform(0, 0, 1);
        p.fill(0, 0, w, h, 0, 0x63313f56);
        p.setTransform(l.dx, l.dy, l.scale);
        new Dialogs(p, ui).content();
    }

    private Dialogs(Ink p, Play ui) {
        this.p = p;
        this.ui = ui;
        int height;
        switch (ui.page) {
            case REPLACE: height = 328; break;
            case RULES: height = 552; break;
            case SETTINGS: height = 440; break;
            case MENU: height = 424; break;
            case WON: height = 370; break;
            case PAUSED: height = 336; break;
            case LEVELS: height = 220 + (LEVEL.length - 1) * 74; break;
            default: throw new IllegalStateException("No dialog for " + ui.page);
        }
        mid = ui.layout.width / 2;
        top = (ui.layout.height - height) / 2;
        shadow(p, mid - WIDTH/2, top, WIDTH, height, 28);
        p.fill(mid - WIDTH/2, top, WIDTH, height, 28, WHITE);
    }

    private void content() {
        Game g = ui.game;
        switch (ui.page) {
            case MENU:
                title("Формуладоку", false);
                caption(93, LEVEL[g.level] + "   ·   " + time(g.elapsed));
                button(151, CONTINUE, "Продолжить", true);
                button(223, NEW, "Новая игра", false);
                button(295, RULES, "Как играть", false);
                button(367, GEAR, "Настройки", false);
                break;
            case PAUSED:
                title("Пауза", false);
                caption(98, "Счёт: " + g.score() + "     ·     " + time(g.elapsed));
                button(167, CONTINUE, "Продолжить", true);
                button(238, NEW, "Новая игра", false);
                link(295, RULES, "Как играть");
                break;
            case LEVELS:
                title("Новая игра", true);
                caption(98, "Выберите сложность");
                for (int i = 0; i < LEVEL.length; i++) button(160 + i*74, LEVELS + i, LEVEL[i], i == g.level);
                break;
            case REPLACE:
                title("Начать заново?", false);
                caption(99, "Текущая игра будет потеряна.");
                caption(127, g.streak > 0 ? "Серия побед прервётся." : "Сложность: " + LEVEL[ui.newLevel]);
                button(194, START, "Начать новую игру", true);
                button(266, BACK, "Отмена", false);
                break;
            case SETTINGS:
                title("Настройки", true);
                boolean[] flags = { g.peers, g.highlight, g.counters, g.largeKeys };
                for (int i = 0; i < flags.length; i++) toggle(i, 124 + i*62, flags[i]);
                button(383, BACK, "Готово", true);
                break;
            case RULES:
                title("Как играть", true);
                MathFace.draw(p, "sqrt(4)", mid - 112, top + 117, 78, 59, BLUE);
                MathFace.draw(p, "3-1", mid, top + 117, 78, 59, BLUE);
                MathFace.draw(p, "log(2,4)", mid + 112, top + 117, 78, 59, BLUE);
                p.center("=", mid - 55, top + 117, 22, REGULAR, MUTED);
                p.center("=", mid + 55, top + 117, 22, REGULAR, MUTED);
                paragraph(180, "В каждой строке, столбце и блоке 3 × 3",
                        "нужны все значения от 1 до 9 без повторов.");
                paragraph(250, "Выберите пустую клетку и нажмите на",
                        "формулу с нужным значением. После",
                        "верного хода на кнопке появится новая.");
                paragraph(344, "Маленькое число показывает, сколько",
                        "таких значений осталось. Удерживайте",
                        "формулу, чтобы увидеть её крупнее.");
                p.center("Верный ход  +10      Ошибка  −5", mid, top + 442, 18, MEDIUM, BLUE);
                button(496, BACK, "Понятно", true);
                break;
            case WON:
                p.dot(mid, top + 64, 34, PALE);
                check(p, mid, top + 64, 1.8f, BLUE);
                p.center("Судоку решено!", mid, top + 138, 30, BOLD, TEXT);
                p.center("Счёт: " + g.score() + "    ·    " + time(g.elapsed), mid, top + 192, 25, MEDIUM, BLUE);
                caption(237, "Ошибок: " + g.errors + "     ·     Серия: " + g.streak);
                button(307, NEW, "Новая игра", true);
                break;
            default: break;
        }
    }

    private void title(String text, boolean back) {
        p.center(text, mid, top + 51, 29, BOLD, TEXT);
        if (back) {
            float x = mid - WIDTH/2 + 44;
            arrow(p, x, top + 51, .85f, active(ui, BACK) ? BLUE : ICON);
            ui.target(BACK, x - 32, top + 16, 64, 68);
        }
    }

    private void caption(float y, String text) { p.center(text, mid, top + y, 19, REGULAR, MUTED); }

    private void paragraph(float y, String... lines) {
        for (String line : lines) {
            p.text(line, mid - 194, top + y + 6, 18, REGULAR, 1, ICON);
            y += 25;
        }
    }

    private void button(float y, int id, String label, boolean primary) {
        float x = mid - WIDTH/2 + 30;
        boolean hot = active(ui, id);
        int color = primary ? (hot ? 0xff1a4ba8 : BLUE) : (hot ? 0xffdce9ff : PALE);
        p.fill(x, top + y - 29, WIDTH - 60, 58, 15, color);
        p.center(label, mid, top + y, 20, MEDIUM, primary ? WHITE : BLUE);
        ui.target(id, x, top + y - 31, WIDTH - 60, 62);
    }

    private void link(float y, int id, String label) {
        p.center(label, mid, top + y, 18, MEDIUM, active(ui, id) ? TEXT : BLUE);
        ui.target(id, mid - 135, top + y - 25, 270, 50);
    }

    private void toggle(int i, float y, boolean on) {
        int id = i + OPTIONS;
        float cy = top + y;
        if (active(ui, id)) p.fill(mid - 206, cy - 30, 412, 60, 12, PAPER);
        p.text(OPTIONS_TEXT[i], mid - 190, cy + 6.5f, 19, MEDIUM, 1, TEXT);
        p.fill(mid + 135, cy - 16, 54, 32, 16, on ? BLUE : 0xffced5e1);
        p.dot(mid + (on ? 173 : 151), cy, 12.5f, WHITE);
        ui.target(id, mid - 206, cy - 30, 412, 60);
    }
}
