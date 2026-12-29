package formuladoku;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;

/** Single-threaded input and clock, driven by the host's UI event loop. */
final class Play {
    enum Page { GAME, MENU, PAUSED, SETTINGS, RULES, LEVELS, REPLACE, WON }
    static final String[] LEVEL = {"Начинающий", "Лёгкий", "Средний", "Сложный", "Экспертный"};
    static final int NONE = -1, KEY = 81, BACK = 90, GEAR = 91, UNDO = 92, PAUSE = 93,
            CONTINUE = 94, NEW = 95, RULES = 96, START = 97, LEVELS = 100, OPTIONS = 110;
    final Random random = new Random();
    final List<Target> targets = new ArrayList<>();
    Game game;
    Page page, prior;
    Layout layout;
    int pressed = NONE, hover = NONE, wrong, newLevel;
    long now, pressedAt, wrongUntil, flashUntil, hintUntil;
    boolean dirty, preview, running = true;
    private long savedAt;

    Play(byte[] state, long now) {
        this.now = savedAt = now;
        game = Game.restore(state);
        if (game == null) game = new Game(random.nextLong(), 0);
        page = game.empty == 0 ? Page.WON : Page.GAME;
        dirty = true;
    }

    boolean tick(long time) {
        long delta = Math.max(0, time - now);
        now = time;
        if (page != Page.GAME || !running) return false;
        long before = game.elapsed / 1000;
        game.elapsed += delta;
        boolean redraw = before != game.elapsed / 1000;
        if (now - savedAt >= 15000) dirty = true;
        if (pressed >= 0 && pressed < BACK && !preview && now - pressedAt >= 310) {
            preview = formula(pressed) != null;
            redraw |= preview;
        }
        if (wrongUntil > 0) {
            if (wrongUntil <= now) { wrongUntil = 0; wrong = 0; }
            redraw = true;
        }
        if (flashUntil > 0) {
            if (flashUntil <= now) flashUntil = 0;
            redraw = true;
        }
        if (hintUntil > 0 && hintUntil <= now) { hintUntil = 0; redraw = true; }
        return redraw;
    }

    void suspend(long time) {
        tick(time);
        running = false;
        if (page == Page.GAME) open(Page.PAUSED);
        dirty = true;
    }

    void resume(long time) { now = time; running = true; }

    byte[] snapshot() {
        savedAt = now;
        dirty = false;
        return game.save();
    }

    String formula(int id) {
        if (id >= 0 && id < KEY) return game.faces[id];
        if (id >= KEY && id < BACK) return game.onKey(game.keys[id - KEY]);
        return null;
    }

    void resize(float width, float height) {
        layout = new Layout(width, height, game.largeKeys);
        cancel();
    }

    void draw(Ink p, int w, int h) {
        if (layout == null || (!layout.wide && layout.large != game.largeKeys)) resize(w, h);
        targets.clear();
        Board.draw(p, this, w, h);
        if (page != Page.GAME) {
            targets.clear();
            Dialogs.draw(p, this, w, h);
        }
    }

    void target(int id, float x, float y, float w, float h) {
        targets.add(new Target(id, x, y, w, h));
    }

    int hit(float px, float py) {
        if (layout == null) return NONE;
        float x = (px - layout.dx) / layout.scale, y = (py - layout.dy) / layout.scale;
        for (Target t : targets) {
            if (x >= t.x && y >= t.y && x < t.x + t.w && y < t.y + t.h) return t.id;
        }
        if (page == Page.GAME && x >= layout.bx && x < layout.bx + Layout.BOARD &&
                y >= layout.by && y < layout.by + Layout.BOARD) {
            return (int)((y - layout.by) / Layout.CELL) * 9 + (int)((x - layout.bx) / Layout.CELL);
        }
        return NONE;
    }

    void down(float x, float y) {
        pressed = hit(x, y);
        pressedAt = now;
        preview = false;
    }

    void move(float x, float y) {
        int id = hit(x, y);
        hover = id;
        if (pressed != NONE && pressed != id) {
            if (preview && id >= 0 && id < BACK) pressed = id;
            else { pressed = NONE; preview = false; }
        }
    }

    void up(float x, float y) {
        int id = hit(x, y);
        boolean commit = id != NONE && id == pressed && (!preview || id < KEY);
        cancel();
        if (commit) action(id);
    }

    void cancel() {
        pressed = hover = NONE;
        preview = false;
    }

    void open(Page next) {
        page = next;
        targets.clear();
        cancel();
        clearFeedback();
        dirty = true;
    }

    private void clearFeedback() {
        wrong = 0;
        wrongUntil = hintUntil = flashUntil = 0;
    }

    boolean back() {
        switch (page) {
            case GAME: open(Page.MENU); break;
            case MENU: case PAUSED: open(Page.GAME); break;
            case LEVELS: open(game.empty == 0 ? Page.WON : Page.MENU); break;
            case REPLACE: open(Page.LEVELS); break;
            case RULES: case SETTINGS: open(prior); break;
            case WON: return false;
        }
        return true;
    }

    void arrow(int dx, int dy) {
        if (page != Page.GAME) return;
        int x = (game.selected % 9 + dx + 9) % 9;
        int y = (game.selected / 9 + dy + 9) % 9;
        action(y * 9 + x);
    }

    void action(int id) {
        if (id == BACK) { back(); return; }
        if (id == GEAR || id == RULES) {
            prior = page;
            open(id == GEAR ? Page.SETTINGS : Page.RULES);
        } else if (id == CONTINUE) {
            open(Page.GAME);
        } else if (id == NEW) {
            open(Page.LEVELS);
        } else if (id >= LEVELS && id < LEVELS + LEVEL.length) {
            newLevel = id - LEVELS;
            if (game.unfinished()) open(Page.REPLACE);
            else action(START);
        } else if (id == START) {
            game = game.next(random.nextLong(), newLevel);
            open(Page.GAME);
        } else if (page == Page.SETTINGS) {
            switch (id - OPTIONS) {
                case 0: game.peers = !game.peers; break;
                case 1: game.highlight = !game.highlight; break;
                case 2: game.counters = !game.counters; break;
                case 3: game.largeKeys = !game.largeKeys; break;
            }
            dirty = true;
        } else if (page == Page.GAME) {
            if (id >= 0 && id < KEY) {
                clearFeedback();
                game.selected = id;
            } else if (id >= KEY && id < BACK) {
                int d = game.keys[id - KEY];
                if (game.remaining(d) == 0) return;
                clearFeedback();
                if (game.digits[game.selected] != 0) {
                    hintUntil = now + 1450;
                } else if (game.play(d)) {
                    flashUntil = now + 310;
                    if (game.empty == 0) open(Page.WON);
                } else {
                    wrong = d;
                    wrongUntil = now + 850;
                }
            } else if (id == UNDO) {
                clearFeedback();
                game.undo();
            } else if (id == PAUSE) open(Page.PAUSED);
            dirty = true;
        }
    }

    static final class Target {
        final int id;
        final float x, y, w, h;
        Target(int id, float x, float y, float w, float h) {
            this.id = id; this.x = x; this.y = y; this.w = w; this.h = h;
        }
    }
}
