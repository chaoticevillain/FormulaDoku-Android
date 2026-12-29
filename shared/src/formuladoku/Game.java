package formuladoku;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.DataOutputStream;
import java.io.IOException;
import java.util.Random;

/** Every accepted move consumes the visible expression for its value. */
final class Game {
    private static final int THREE_LEVEL_SAVE = 0x46440101;
    private static final int SAVE_VERSION = 0x46440102;
    private final long seed;
    final int level;
    final Puzzle puzzle;
    final int[] digits = new int[81];
    final String[] faces = new String[81];
    private final String[][] decks = new String[10][];
    private final int[] used = new int[10];
    private final int[] history = new int[81];
    final int[] keys = {1,2,3,4,5,6,7,8,9};
    int selected, moves, streak, errors, empty;
    long elapsed;
    boolean highlight = true, peers = true, counters = true, largeKeys = true;

    Game(long seed, int level) {
        this.seed = seed;
        this.level = level;
        Random random = new Random(seed);
        puzzle = Puzzle.generate(level, random);
        for (int d = 1; d <= 9; d++) decks[d] = Formulas.draw(d, random);
        for (int i = keys.length - 1; i > 0; i--) {
            int j = random.nextInt(i + 1);
            int t = keys[i]; keys[i] = keys[j]; keys[j] = t;
        }
        selected = -1;
        for (int i = 0; i < 81; i++) {
            int d = puzzle.givens[i];
            if (d != 0) place(i, d);
            else {
                if (selected == -1) selected = i;
                empty++;
            }
        }
    }

    Game next(long newSeed, int newLevel) {
        Game g = new Game(newSeed, newLevel);
        g.streak = unfinished() ? 0 : streak;
        g.highlight = highlight;
        g.peers = peers;
        g.counters = counters;
        g.largeKeys = largeKeys;
        return g;
    }

    boolean unfinished() { return empty != 0 && (moves > 0 || errors > 0); }
    int score() { return Math.max(0, moves * 10 - errors * 5); }
    int remaining(int d) { return 9 - used[d]; }
    String onKey(int d) { return remaining(d) == 0 ? null : decks[d][used[d]]; }

    private void place(int i, int d) {
        digits[i] = d;
        faces[i] = decks[d][used[d]++];
    }

    boolean play(int d) {
        if (digits[selected] != 0 || remaining(d) == 0) return false;
        if (puzzle.solution[selected] != d) {
            errors++;
            return false;
        }
        place(selected, d);
        history[moves++] = selected;
        if (--empty == 0) streak++;
        return true;
    }

    void undo() {
        if (moves == 0 || empty == 0) return;
        selected = history[--moves];
        used[digits[selected]]--;
        digits[selected] = 0;
        faces[selected] = null;
        empty++;
    }

    // The generator and decks are deterministic. Replay only the accepted moves.
    byte[] save() {
        ByteArrayOutputStream buffer = new ByteArrayOutputStream();
        try (DataOutputStream out = new DataOutputStream(buffer)) {
            out.writeInt(SAVE_VERSION);
            out.writeLong(seed);
            out.writeByte(level);
            out.writeByte(moves);
            for (int i = 0; i < moves; i++) out.writeByte(history[i]);
            out.writeByte(selected);
            out.writeLong(elapsed);
            out.writeInt(errors);
            out.writeInt(streak);
            out.writeBoolean(highlight);
            out.writeBoolean(peers);
            out.writeBoolean(counters);
            out.writeBoolean(largeKeys);
        } catch (IOException e) {
            throw new AssertionError(e);
        }
        return buffer.toByteArray();
    }

    static Game restore(byte[] data) {
        if (data == null) return null;
        try (DataInputStream in = new DataInputStream(new ByteArrayInputStream(data))) {
            int version = in.readInt();
            if (version != SAVE_VERSION && version != THREE_LEVEL_SAVE) return null;
            long seed = in.readLong();
            int level = in.readUnsignedByte();
            if (version == THREE_LEVEL_SAVE) {
                if (level > 2) return null;
                // Inserting Easy shifted the old Medium and Hard indices up by one.
                if (level > 0) level++;
            }
            if (level >= Puzzle.LEVEL_COUNT) return null;
            Game g = new Game(seed, level);
            int moves = in.readUnsignedByte();
            for (int i = 0; i < moves; i++) {
                g.selected = in.readUnsignedByte();
                if (g.selected >= 81 || !g.play(g.puzzle.solution[g.selected])) return null;
            }
            g.selected = in.readUnsignedByte();
            g.elapsed = in.readLong();
            g.errors = in.readInt();
            g.streak = in.readInt();
            if (g.selected >= 81 || g.elapsed < 0 || g.errors < 0 || g.streak < 0) return null;
            g.highlight = in.readBoolean();
            g.peers = in.readBoolean();
            g.counters = in.readBoolean();
            boolean largeKeys = in.readBoolean();
            g.largeKeys = version == THREE_LEVEL_SAVE || largeKeys;
            return g;
        } catch (IOException e) {
            return null;
        }
    }
}
