package formuladoku;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class PuzzleTest {
    private static void check(boolean condition, String description) {
        if (!condition) throw new AssertionError(description);
    }

    private static void checkSolution(int[] grid) {
        for (int group = 0; group < 9; group++) {
            int row = 0, col = 0, box = 0;
            for (int i = 0; i < 9; i++) {
                row |= 1 << grid[group * 9 + i];
                col |= 1 << grid[i * 9 + group];
                box |= 1 << grid[(group / 3 * 3 + i / 3) * 9 + group % 3 * 3 + i % 3];
            }
            check(row == 1022 && col == 1022 && box == 1022, "Invalid solution");
        }
    }

    // Independent check of naked singles and (optionally) hidden singles.
    private static boolean solveBySingles(Puzzle puzzle, boolean hidden) {
        int[] cells = puzzle.givens.clone();
        int[] candidates = new int[81];
        boolean changed;
        do {
            changed = false;
            for (int i = 0; i < 81; i++) {
                if (cells[i] != 0) continue;
                candidates[i] = 1022;
                for (int j = 0; j < 81; j++) {
                    if (i / 9 == j / 9 || i % 9 == j % 9 ||
                            (i / 27 == j / 27 && i % 9 / 3 == j % 9 / 3)) candidates[i] &= ~(1 << cells[j]);
                }
                if (Integer.bitCount(candidates[i]) == 1) {
                    cells[i] = Integer.numberOfTrailingZeros(candidates[i]);
                    changed = true;
                }
            }
            if (changed || !hidden) continue;
            // A forced value must be the solution digit. Look for any alternative
            // locations for that digit in each of the cell's three units.
            for (int i = 0; i < 81; i++) {
                if (cells[i] != 0) continue;
                boolean row = false, col = false, box = false;
                int digit = puzzle.solution[i];
                for (int j = 0; j < 81; j++) {
                    if (i == j || cells[j] != 0 || (candidates[j] & (1 << digit)) == 0) continue;
                    if (i / 9 == j / 9) row = true;
                    if (i % 9 == j % 9) col = true;
                    if (i / 27 == j / 27 && i % 9 / 3 == j % 9 / 3) box = true;
                }
                if (!row || !col || !box) {
                    cells[i] = digit;
                    changed = true;
                }
            }
        } while (changed);
        return Arrays.equals(cells, puzzle.solution);
    }

    // Include the next random value, since the formula decks use this same stream.
    private static long legacyFingerprint(int level) {
        Random random = new Random(1987456);
        long result = 0;
        for (int i = 0; i < 100; i++) {
            Puzzle p = Puzzle.generate(level, random);
            result = 31 * result + Arrays.hashCode(p.solution);
            result = 31 * result + Arrays.hashCode(p.givens);
            result = 31 * result + random.nextLong();
        }
        return result;
    }

    public static void main(String[] args) {
        check(legacyFingerprint(0) == -2250253789868687336L, "Legacy beginner seed mismatch");
        check(legacyFingerprint(2) == -7526275009762457003L, "Legacy medium seed mismatch");
        check(legacyFingerprint(3) == -3323913955319896380L, "Legacy hard seed mismatch");
        int[] grid = new int[81];
        check(Puzzle.countSolutions(grid) == 2, "Empty board has multiple solutions");
        grid[0] = 4;
        for (int index : new int[]{8, 72, 10}) {
            grid[index] = 4;
            check(Puzzle.countSolutions(grid) == 0, "Duplicate in a unit");
            grid[index] = 0;
        }
        grid[0] = 10;
        check(Puzzle.countSolutions(grid) == 0, "Value out of range");
        for (int i = 0; i < 8; i++) grid[i] = i + 1;
        grid[17] = 9;
        check(Puzzle.countSolutions(grid) == 0, "No legal move in last cell of top row");

        Random random = new Random(49123);
        int samples = args.length == 0 ? 100 : Integer.parseInt(args[0]);
        Set<String> seen = new HashSet<String>();
        int[] targets = {44, 40, 35, 28, 25};
        check(Puzzle.LEVEL_COUNT == targets.length, "Difficulty count");
        for (int level = 0; level < Puzzle.LEVEL_COUNT; level++) {
            int singles = 0;
            long[] times = new long[samples];
            for (int n = 0; n < samples; n++) {
                long start = System.nanoTime();
                Puzzle p = Puzzle.generate(level, random);
                times[n] = System.nanoTime() - start;
                checkSolution(p.solution);
                check(seen.add(Arrays.toString(p.solution)), "Repeated grid");
                int[] before = p.givens.clone();
                check(Puzzle.countSolutions(p.givens) == 1, "Grid must have one solution");
                check(Arrays.equals(before, p.givens), "Counting must preserve givens");
                int clues = 0;
                for (int i = 0; i < 81; i++) {
                    if (p.givens[i] == 0) continue;
                    check(p.givens[i] == p.solution[i], "Incorrect clue");
                    clues++;
                }
                check(clues >= targets[level] && clues <= (level == 4 ? 27 : targets[level] + 3), "Wrong clue count");
                if (solveBySingles(p, false)) {
                    singles++;
                    check(level < 3, "Hard puzzle only needs singles");
                } else check(level > 1, "Easy puzzle requires more than singles");
                if (level == 4) check(!solveBySingles(p, true), "Expert puzzle only needs singles");
            }
            Arrays.sort(times);
            long total = 0;
            for (long time : times) total += time;
            System.out.printf("Level %d: %d unique, %d naked singles only. Mean %.3f ms, p99 %.3f ms, max %.3f ms%n",
                    level, samples, singles, total / 1e6 / samples, times[samples * 99 / 100] / 1e6, times[samples - 1] / 1e6);
        }
    }
}
