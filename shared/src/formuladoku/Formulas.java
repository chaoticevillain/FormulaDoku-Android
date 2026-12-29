package formuladoku;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;

/** Compact ASCII expressions for the shared math renderer. */
public final class Formulas {
    private Formulas() {}

    public static String[] all(int digit) {
        return new Pool(digit).remaining().toArray(new String[0]);
    }

    /** One expression per 3x3 box, with a mix of operations even for prime digits. */
    public static String[] draw(int digit, Random random) {
        Pool pool = new Pool(digit);
        List<String> hand = new ArrayList<>(9);
        hand.add(take(pool.arithmetic, random));
        hand.add(take(pool.arithmetic, random));
        hand.add(take(pool.fractions, random));
        hand.add(take(pool.roots, random));
        hand.add(take(pool.powers, random));
        hand.add(take(random.nextBoolean() ? pool.logs : pool.factorials, random));

        List<String> rest = pool.remaining();
        while (hand.size() < 9) hand.add(take(rest, random));
        Collections.shuffle(hand, random);
        return hand.toArray(new String[0]);
    }

    private static String take(List<String> options, Random random) {
        return options.remove(random.nextInt(options.size()));
    }

    private static String offset(String atom, int value, int target) {
        int delta = target - value;
        if (delta == 0) return atom;
        return atom + (delta > 0 ? "+" : "") + delta;
    }

    private static final class Pool {
        final List<String> arithmetic = new ArrayList<>();
        final List<String> fractions = new ArrayList<>();
        final List<String> roots = new ArrayList<>();
        final List<String> powers = new ArrayList<>();
        final List<String> factorials = new ArrayList<>();
        final List<String> logs = new ArrayList<>();
        final List<String> mixed = new ArrayList<>();

        Pool(int d) {
            if (d < 1 || d > 9) throw new IllegalArgumentException("Expected 1..9");
            for (int i = 1; i < d; i++) arithmetic.add(i + "+" + (d - i));
            for (int i = 1; i <= 12; i++) arithmetic.add((d + i) + "-" + i);
            for (int i = 2; i < d; i++) {
                if (d % i == 0) arithmetic.add(i + "*" + (d / i));
            }
            for (int i = 2; i <= 19; i++) fractions.add((d * i) + "/" + i);

            roots.add("sqrt(" + d * d + ")");
            roots.add("cbrt(" + d * d * d + ")");
            for (int i = 2; i <= 9; i++) {
                String root = "sqrt(" + i * i + ")";
                mixed.add((d * i) + "/" + root);
                if (i <= 3 && i != d) mixed.add(offset(root, i, d));
                if (i * i > d && i * i % d == 0) powers.add(i + "^2/" + (i * i / d));
                if (d == 1) powers.add(i + "^0");

                int argument = 1;
                for (int j = 0; j < d; j++) argument *= i;
                if (argument < 1000) logs.add("log(" + i + "," + argument + ")");
            }
            powers.add(offset("2^2", 4, d));
            powers.add(offset("2^3", 8, d));
            powers.add(offset("3^2", 9, d));

            if (d == 1) {
                factorials.add("0!");
                factorials.add("1!");
            }
            factorials.add(offset("2!", 2, d));
            factorials.add(offset("3!", 6, d));
            if (24 % d == 0) factorials.add("4!/" + 24 / d);
        }

        List<String> remaining() {
            List<String> result = new ArrayList<>();
            result.addAll(arithmetic);
            result.addAll(fractions);
            result.addAll(roots);
            result.addAll(powers);
            result.addAll(factorials);
            result.addAll(logs);
            result.addAll(mixed);
            return result;
        }
    }
}
