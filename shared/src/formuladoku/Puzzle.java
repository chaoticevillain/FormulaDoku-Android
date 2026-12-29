package formuladoku;

import java.util.Random;

/** A row-major 9x9 grid. Zero marks an empty cell in the starting position. */
public final class Puzzle {
    public final int[] solution;
    public final int[] givens;

    private Puzzle(int[] solution, int[] givens) {
        this.solution = solution;
        this.givens = givens;
    }

    private static final int[] MIN_CLUES = {44, 40, 35, 28, 25};
    public static final int LEVEL_COUNT = MIN_CLUES.length;

    /** Beginner, easy, medium, hard and expert (levels 0 through 4). */
    public static Puzzle generate(int level, Random random) {
        if (level < 0 || level >= LEVEL_COUNT) throw new IllegalArgumentException("Invalid level");
        if (random == null) throw new NullPointerException("random");
        int target = MIN_CLUES[level] + random.nextInt(level == 4 ? 3 : 4);
        while (true) {
            int[] solution = new int[81];
            new Search(solution, random, false).solve(1);
            int[] clues = solution.clone();
            int left = 81;

            // Prefer a rotationally symmetric layout. The center is its own pair.
            if (target % 2 == 0) {
                clues[40] = 0;
                left--;
            }
            for (int i : shuffled(40, random)) {
                if (left == target) break;
                int j = 80 - i;
                clues[i] = clues[j] = 0;
                if (canSolve(clues, level)) {
                    left -= 2;
                } else {
                    clues[i] = solution[i];
                    clues[j] = solution[j];
                }
            }
            // When all remaining pairs are essential, try single cells.
            if (left > target) {
                for (int i : shuffled(81, random)) {
                    if (left == target) break;
                    if (clues[i] == 0) continue;
                    clues[i] = 0;
                    if (canSolve(clues, level)) left--;
                    else clues[i] = solution[i];
                }
            }
            if (left != target) continue;
            // Hard grids must require at least one step beyond naked singles.
            if (level == 3 && canSolve(clues, 0)) continue;
            // Expert grids must resist both naked and hidden singles.
            if (level == 4 && solvedBySingles(clues)) continue;
            return new Puzzle(solution, clues);
        }
    }

    private static int[] shuffled(int size, Random random) {
        int[] order = new int[size];
        for (int i = 0; i < size; i++) {
            int j = random.nextInt(i + 1);
            order[i] = order[j];
            order[j] = i;
        }
        return order;
    }

    private static boolean canSolve(int[] board, int level) {
        // A chain of forced moves to a full grid also proves uniqueness.
        return new Search(board, null, level <= 1).solve(2) == 1;
    }

    private static boolean solvedBySingles(int[] clues) {
        int[] cells = clues.clone();
        Search s = new Search(cells, null, true);
        for (int i = 0; i < 81; i++) if (cells[i] != 0) s.toggle(i, 1 << cells[i]);
        int[] options = new int[81], seen = new int[27], repeated = new int[27];
        while (true) {
            java.util.Arrays.fill(seen, 0);
            java.util.Arrays.fill(repeated, 0);
            int blanks = 0;
            for (int i = 0; i < 81; i++) {
                if (cells[i] != 0) continue;
                blanks++;
                int mask = options[i] = s.available(i);
                // Track candidates occurring more than once in each row, column and box.
                int row = i / 9, col = 9 + i % 9, box = 18 + i / 27 * 3 + i % 9 / 3;
                repeated[row] |= seen[row] & mask;
                repeated[col] |= seen[col] & mask;
                repeated[box] |= seen[box] & mask;
                seen[row] |= mask;
                seen[col] |= mask;
                seen[box] |= mask;
            }
            if (blanks == 0) return true;
            boolean progress = false;
            for (int i = 0; i < 81; i++) {
                if (cells[i] != 0) continue;
                int mask = options[i];
                if (Integer.bitCount(mask) > 1) {
                    mask &= ~(repeated[i / 9] & repeated[9 + i % 9] & repeated[18 + i / 27 * 3 + i % 9 / 3]);
                }
                if (mask == 0) continue;
                cells[i] = Integer.numberOfTrailingZeros(mask);
                s.toggle(i, mask);
                progress = true;
            }
            if (!progress) return false;
        }
    }

    /** Returns 0 (unsolvable), 1 (unique) or 2 (multiple), leaving board unchanged. */
    public static int countSolutions(int[] board) {
        if (board == null || board.length != 81) throw new IllegalArgumentException("Expected 81 cells");
        return new Search(board.clone(), null, false).solve(2);
    }

    private static final class Search {
        final int[] board;
        final int[] rows = new int[9], cols = new int[9], boxes = new int[9];
        final Random random;
        final boolean singlesOnly;

        Search(int[] board, Random random, boolean singlesOnly) {
            this.board = board;
            this.random = random;
            this.singlesOnly = singlesOnly;
        }

        int solve(int limit) {
            for (int i = 0; i < board.length; i++) {
                int digit = board[i];
                if (digit == 0) continue;
                if (digit < 1 || digit > 9) return 0;
                int bit = 1 << digit;
                if ((available(i) & bit) == 0) return 0;
                toggle(i, bit);
            }
            return search(limit);
        }

        private int available(int i) {
            return 0x3fe & ~(rows[i / 9] | cols[i % 9] | boxes[(i / 27) * 3 + i % 9 / 3]);
        }

        private void toggle(int i, int bit) {
            rows[i / 9] ^= bit;
            cols[i % 9] ^= bit;
            boxes[(i / 27) * 3 + i % 9 / 3] ^= bit;
        }

        private int search(int limit) {
            int cell = -1, mask = 0, fewest = 10;
            for (int i = 0; i < 81; i++) {
                if (board[i] != 0) continue;
                int options = available(i);
                int count = Integer.bitCount(options);
                if (count == 0) return 0;
                if (count < fewest) {
                    cell = i;
                    mask = options;
                    fewest = count;
                    if (count == 1) break;
                }
            }
            if (cell == -1) return 1;
            if (singlesOnly && fewest > 1) return 0;

            int found = 0;
            while (mask != 0 && found < limit) {
                int choices = mask;
                if (random != null && fewest > 1) {
                    int skip = random.nextInt(Integer.bitCount(mask));
                    while (skip-- > 0) choices &= choices - 1;
                }
                int bit = Integer.lowestOneBit(choices);
                mask ^= bit;
                board[cell] = Integer.numberOfTrailingZeros(bit);
                toggle(cell, bit);
                found += search(limit - found);
                // Only generation keeps the first successful path on the board.
                if (random != null && found > 0) return found;
                toggle(cell, bit);
                board[cell] = 0;
            }
            return found;
        }
    }
}
