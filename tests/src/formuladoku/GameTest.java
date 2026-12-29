package formuladoku;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Base64;
import java.util.Collections;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Random;
import java.util.Set;

import static formuladoku.Play.*;

/** Standalone game and controller tests. Time, shuffled moves and seeds are reproducible. */
public final class GameTest {
    private static final Map<String, Integer> VALUES = new HashMap<>();

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static int key(Game g, int d) {
        for (int i = 0; i < 9; i++) if (g.keys[i] == d) return KEY + i;
        throw new AssertionError("Missing key for " + d);
    }

    private static String[] panel(Game g) {
        String[] result = new String[10];
        for (int d = 1; d <= 9; d++) result[d] = g.onKey(d);
        return result;
    }

    private static void verifyBoard(Game g) {
        Set<String> seen = new HashSet<>();
        int[] boxes = new int[10];
        int[] counts = new int[10];
        int blanks = 0;
        for (int i = 0; i < 81; i++) {
            int d = g.digits[i];
            if (d == 0) {
                check(g.faces[i] == null && g.puzzle.givens[i] == 0, "Invalid blank");
                blanks++;
                continue;
            }
            String face = g.faces[i];
            check(d == g.puzzle.solution[i] && Integer.valueOf(d).equals(VALUES.get(face)), "Wrong face");
            check(seen.add(face), "Repeated expression: " + face);
            boxes[d] |= 1 << (i / 27 * 3 + i % 9 / 3);
            counts[d]++;
        }
        check(g.empty == blanks, "Incorrect blank count");
        for (int d = 1; d <= 9; d++) {
            check(Integer.bitCount(boxes[d]) == counts[d], "Duplicate digit in a box");
            check(g.remaining(d) == 9 - counts[d], "Incorrect key counter");
            String next = g.onKey(d);
            if (counts[d] == 9) check(next == null, "Completed digit still available");
            else check(Integer.valueOf(d).equals(VALUES.get(next)) && seen.add(next), "Invalid panel");
        }
    }

    private static Play reload(Play p) {
        Game old = p.game;
        byte[] save = p.snapshot();
        Play restored = new Play(save, p.now + 2000);
        Game g = restored.game;
        check(Arrays.equals(save, g.save()), "Saved state did not round-trip");
        check(Arrays.equals(old.puzzle.solution, g.puzzle.solution) &&
                Arrays.equals(old.puzzle.givens, g.puzzle.givens) && Arrays.equals(old.keys, g.keys) &&
                Arrays.equals(old.digits, g.digits) && Arrays.equals(old.faces, g.faces) &&
                Arrays.equals(panel(old), panel(g)), "Seed or move replay changed the board");
        return restored;
    }

    private static void upgrade() {
        // Generated with the 1.0 desktop jar, four correct moves on each original level.
        String[] old = {
            "RkQBAQAAAAADplEPAAQFBgsNDQAAAAAAALuVAAAAAAAAAAQBAQEA",
            "RkQBAQAAAAADplEQAQQBBQYHBwAAAAAAALuVAAAAAAAAAAQBAQEA",
            "RkQBAQAAAAADplERAgQAAQQGBgAAAAAAALuVAAAAAAAAAAQBAQEA"
        };
        int[] levels = {0, 2, 3};
        int[] digits = {713433988, 1071173804, 1051417016};
        int[] faces = {1676525800, -1892493642, -1561217632};
        int[] keys = {1639902590, -248291748, -1008200924};
        for (int i = 0; i < old.length; i++) {
            Game g = Game.restore(Base64.getDecoder().decode(old[i]));
            check(g != null && g.level == levels[i] && g.moves == 4 && g.largeKeys, "Save upgrade");
            check(g.streak == 4 && g.elapsed == 48021 && Arrays.hashCode(g.digits) == digits[i] &&
                    Arrays.hashCode(g.faces) == faces[i] && Arrays.hashCode(g.keys) == keys[i], "Changed old game");
            g.largeKeys = false;
            check(!Game.restore(g.save()).largeKeys, "Compact mode was not saved");
        }
    }

    private static void checkClockAndControls() {
        Play p = new Play(new Game(42, 0).save(), 3000);
        Game g = p.game;
        p.snapshot();
        check(!p.tick(3999) && p.tick(4000) && !p.dirty, "Clock redraw");
        p.tick(18000);
        check(p.dirty && g.elapsed == 15000, "Autosave interval");
        p.action(PAUSE);
        p.tick(30000);
        p.action(RULES);
        p.tick(33000);
        p.back();
        check(p.page == Page.PAUSED && g.elapsed == 15000, "Pause and rules");
        p.action(CONTINUE);
        p.suspend(34000);
        p.tick(45000);
        p.resume(47000);
        p.tick(49000);
        check(p.page == Page.PAUSED && g.elapsed == 16000, "Background time counted");
        p.back();
        p.tick(50000);
        check(g.elapsed == 17000, "Resume");

        int cell = g.selected, right = g.puzzle.solution[cell];
        int wrong = 1;
        while (wrong == right || g.remaining(wrong) == 0) wrong++;
        String[] before = panel(g);
        p.action(key(g, wrong));
        check(g.errors == 1 && g.score() == 0 && p.wrong == wrong && g.unfinished(), "Wrong move");
        check(Arrays.equals(before, panel(g)) && g.digits[cell] == 0, "Incorrect move consumed a face");
        p.tick(51000);
        check(p.wrong == 0, "Error persisted");
        p.action(key(g, right));
        check(g.score() == 5 && p.flashUntil > p.now, "Scoring");
        p.action(key(g, wrong));
        check(g.errors == 1 && g.moves == 1 && p.hintUntil > p.now, "Occupied cell accepted a move");
        p.action(UNDO);
        check(g.selected == cell && g.digits[cell] == 0 && g.moves == 0 && g.score() == 0 &&
                g.errors == 1 && Arrays.equals(before, panel(g)), "Undo changed score or deck");

        p.action(0);
        p.arrow(-1, -1);
        check(g.selected == 80, "Grid navigation");
        p.resize(720, 1600);
        Layout l = p.layout;
        float cx = l.dx + l.scale * l.cellX(cell), cy = l.dy + l.scale * l.cellY(cell);
        p.down(cx, cy);
        p.up(cx, cy);
        check(g.selected == cell, "Touch selection");
        int id = key(g, right);
        float x = l.keyCenterX(id - KEY), y = l.keyCenterY(id - KEY);
        p.target(id, x - 10, y - 10, 20, 20);
        x = l.dx + l.scale * x;
        y = l.dy + l.scale * y;
        p.down(x, y);
        p.tick(p.now + 400);
        check(p.preview && p.formula(id).equals(before[right]), "Long press preview");
        p.up(x, y);
        check(!p.preview && g.moves == 0, "Preview committed a move");
        p.down(x, y);
        p.up(x, y);
        check(g.moves == 1, "Short tap ignored");
    }

    private static Play complete(Play p, Random random, int streak) {
        Game g = p.game;
        check(!g.unfinished() && g.moves == 0 && g.elapsed == 0 && g.errors == 0, "Dirty new game");
        check(Arrays.equals(g.digits, g.puzzle.givens) && g.digits[g.selected] == 0, "Bad initial board");
        check(g.largeKeys && !g.peers && !g.highlight && !g.counters, "Settings lost");
        verifyBoard(g);
        List<Integer> order = new ArrayList<>();
        for (int i = 0; i < 81; i++) if (g.digits[i] == 0) order.add(i);
        Collections.shuffle(order, random);
        int moves = 0;
        for (int cell : order) {
            int d = g.puzzle.solution[cell];
            String[] before = panel(g);
            p.action(cell);
            int id = key(g, d);
            check(before[d].equals(p.formula(id)), "Displayed key mismatch");
            p.tick(p.now + 150);
            p.action(id);
            check(g.moves == ++moves && before[d].equals(g.faces[cell]), "Panel face not placed");
            for (int other = 1; other <= 9; other++) {
                check(Objects.equals(before[other], g.onKey(other)) == (other != d), "Panel rotation");
            }
            if (moves == order.size() / 2) {
                p = reload(p);
                g = p.game;
                check(p.page == Page.GAME && g.unfinished(), "Midgame restore");
                p.action(UNDO);
                check(g.selected == cell && g.faces[cell] == null && Arrays.equals(before, panel(g)), "Restored undo");
                p.action(id);
                verifyBoard(g);
            }
        }
        verifyBoard(g);
        check(p.page == Page.WON && g.empty == 0 && g.streak == streak && !g.unfinished(), "Victory");
        check(g.score() == moves * 10 && Arrays.equals(g.digits, g.puzzle.solution), "Final score or grid");
        g.undo();
        p.tick(p.now + 5000);
        check(g.empty == 0 && g.elapsed == moves * 150L, "Victory was not final");
        p = reload(p);
        check(p.page == Page.WON && p.game.streak == streak, "Restored win");
        return p;
    }

    public static void main(String[] args) {
        for (int d = 1; d <= 9; d++) for (String face : Formulas.all(d)) VALUES.put(face, d);
        check(LEVEL.length == Puzzle.LEVEL_COUNT && LEVEL.length == 5, "Difficulty menu");
        upgrade();
        checkClockAndControls();
        int samples = args.length == 0 ? 150 : Integer.parseInt(args[0]);
        Random random = new Random(97132);
        Play p = new Play(new Game(random.nextLong(), 0).save(), 0);
        check(p.game.largeKeys, "New games must have large keys by default");
        p.action(GEAR);
        for (int i = 0; i < 3; i++) p.action(OPTIONS + i);
        p.action(OPTIONS + 3);
        check(!p.game.largeKeys, "Cannot switch to compact keys");
        p.action(OPTIONS + 3);
        p.back();
        p = reload(p);
        for (int n = 0; n < samples; n++) {
            p = complete(p, random, n + 1);
            Game last = p.game;
            p.random.setSeed(random.nextLong());
            p.action(NEW);
            p.action(LEVELS + (n + 1) % LEVEL.length);
            check(p.page == Page.GAME && p.game.level == (n + 1) % LEVEL.length && p.game.streak == n + 1,
                    "Wrong level or streak");
            check(!Arrays.equals(last.puzzle.solution, p.game.puzzle.solution), "Repeated game");
        }
        Game current = p.game;
        p.action(key(current, current.puzzle.solution[current.selected]));
        p.back();
        p.action(NEW);
        p.action(LEVELS + 2);
        check(p.page == Page.REPLACE, "Missing replacement confirmation");
        p.back();
        check(p.page == Page.LEVELS && p.game == current, "Cancel discarded current game");
        p.action(LEVELS + 1);
        p.action(START);
        check(p.page == Page.GAME && p.game.level == 1 && p.game.streak == 0, "Abandonment");
        byte[] data = current.save();
        check(Game.restore(null) == null && Game.restore(Arrays.copyOf(data, data.length - 1)) == null,
                "Incomplete save accepted");
        data[0] ^= 1;
        check(Game.restore(data) == null, "Invalid version accepted");
        System.out.println("GameTest passed: " + samples + " complete games, controls, clock and restoration");
    }
}
