package formuladoku;

import java.util.Arrays;
import java.util.HashSet;
import java.util.Random;
import java.util.Set;

public final class FormulasTest {
    public static void main(String[] args) {
        Random random = new Random(584173);
        Set<String> all = new HashSet<>();
        for (int digit = 1; digit <= 9; digit++) {
            Set<String> bank = new HashSet<>();
            for (String expression : Formulas.all(digit)) {
                check(evaluate(expression) == digit, "Wrong value: " + expression);
                check(all.add(expression), "Duplicate: " + expression);
                bank.add(expression);
            }
            check(bank.size() >= 50, "Too few choices for " + digit);
            Set<String> seen = new HashSet<>();
            for (int game = 0; game < 500; game++) {
                String[] hand = Formulas.draw(digit, random);
                Set<String> unique = new HashSet<>(Arrays.asList(hand));
                check(hand.length == 9 && unique.size() == 9, "Invalid deal");
                check(bank.containsAll(unique), "Unexpected formula");
                String text = Arrays.toString(hand);
                check(text.contains("/") && text.contains("^") && text.contains("rt(")
                        && (text.contains("!") || text.contains("log(")), "Low variety");
                seen.addAll(unique);
            }
            check(seen.equals(bank), "Unused formulas for " + digit);
            System.out.println(digit + " -> " + bank.size() + " verified expressions");
        }
        check(all.containsAll(Arrays.asList("log(3,3)", "sqrt(1)", "7/7", "8^0",
                "sqrt(4)", "1+1", "3-1", "log(2,4)")), "Missing examples");
    }

    // Independent integer evaluator. Reject truncated division and inexact radicals/logs.
    private static int evaluate(String s) {
        check(!s.matches("[0-9]+"), "Bare digit");
        for (int index = 0; index < s.length(); index++) {
            char op = s.charAt(index);
            if ("+-*/".indexOf(op) == -1) continue;
            int left = atom(s.substring(0, index)), right = atom(s.substring(index + 1));
            switch (op) {
                case '+': return left + right;
                case '-': return left - right;
                case '*': return left * right;
                case '/':
                    check(right != 0 && left % right == 0, "Inexact ratio: " + s);
                    return left / right;
                default: throw new AssertionError(op);
            }
        }
        return atom(s);
    }

    private static int atom(String s) {
        if (s.matches("[0-9]{1,3}")) return Integer.parseInt(s);
        if (s.matches("[0-9]!")) {
            int value = 1;
            for (int n = s.charAt(0) - '0'; n > 1; n--) value *= n;
            return value;
        }
        if (s.matches("[1-9]\\^[0-9]")) {
            return (int) Math.pow(s.charAt(0) - '0', s.charAt(2) - '0');
        }
        if (s.matches("(sqrt|cbrt)\\([0-9]{1,3}\\)")) {
            int x = Integer.parseInt(s.substring(5, s.length() - 1));
            for (int n = 1; n <= 9; n++) {
                if ((s.startsWith("sqrt") ? n * n : n * n * n) == x) return n;
            }
        }
        if (s.matches("log\\([2-9],[0-9]{1,3}\\)")) {
            int base = s.charAt(4) - '0';
            int x = Integer.parseInt(s.substring(6, s.length() - 1));
            for (int n = 1; n <= 9; n++) {
                if (Math.pow(base, n) == x) return n;
            }
        }
        throw new AssertionError("Invalid atom: " + s);
    }

    private static void check(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }
}
