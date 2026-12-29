package formuladoku;

import java.util.HashMap;
import java.util.Map;

/** Small typesetter for the limited expression grammar in Formulas. */
final class MathFace {
    private static final Map<String, MathFace> cache = new HashMap<>();
    private final Atom left, right;
    private final char op;
    private final float width;

    private MathFace(String expression) {
        int i = 0;
        while (i < expression.length() && "+-*/".indexOf(expression.charAt(i)) < 0) i++;
        left = new Atom(expression.substring(0, i));
        if (i == expression.length()) {
            op = 0;
            right = null;
            width = left.width;
        } else {
            op = expression.charAt(i);
            right = new Atom(expression.substring(i + 1));
            width = op == '/' ? Math.max(left.width, right.width) + .21f :
                    left.width + right.width + (op == '*' ? .40f : .76f);
        }
    }

    static void draw(Ink p, String expression, float x, float y, float w, float h, int color) {
        MathFace face = cache.get(expression);
        if (face == null) {
            face = new MathFace(expression);
            cache.put(expression, face);
        }
        face.paint(p, x, y, w, h, color);
    }

    private void paint(Ink p, float x, float y, float w, float h, int color) {
        if (op == '/') {
            float size = Math.min(h * .482f, w / width);
            left.paint(p, x - left.width * size / 2, y - size * .555f, size, size, color);
            right.paint(p, x - right.width * size / 2, y + size * .555f, size, size, color);
            float line = width * size / 2;
            p.line(x - line, y, x + line, y, size * .072f, color);
        } else {
            float sy = Math.min(h * .76f, w / (width * .80f));
            float sx = Math.min(sy, w / width);
            float start = x - sx * width / 2;
            left.paint(p, start, y, sx, sy, color);
            if (right == null) return;
            float end = x + sx * width / 2 - sx * right.width;
            float mid = (start + sx * left.width + end) / 2;
            if (op == '*') p.dot(mid, y, .085f * sy, color);
            else {
                p.line(mid - .228f * sx, y, mid + .228f * sx, y, .083f * sx, color);
                if (op == '+') p.line(mid, y - .228f * sx, mid, y + .228f * sx, .083f * sx, color);
            }
            right.paint(p, end, y, sx, sy, color);
        }
    }

    private static final class Atom {
        final char type;
        final String body, script;
        final float width;

        Atom(String s) {
            if (s.startsWith("sqrt") || s.startsWith("cbrt")) {
                type = s.charAt(0);
                body = s.substring(5, s.length() - 1);
                script = type == 'c' ? "3" : "";
                width = .70f + body.length() * .56f;
            } else if (s.startsWith("log")) {
                type = 'l';
                script = s.substring(4, s.indexOf(','));
                body = s.substring(s.indexOf(',') + 1, s.length() - 1);
                width = 1.77f + body.length() * .56f;
            } else if (s.contains("^")) {
                type = '^';
                body = s.substring(0, s.indexOf('^'));
                script = s.substring(s.indexOf('^') + 1);
                width = .56f * body.length() + .42f;
            } else {
                type = 'n';
                body = s;
                script = "";
                width = .56f * body.length() - (body.endsWith("!") ? .25f : 0);
            }
        }

        private void glyph(Ink p, String s, float x, float baseline, float w, float h, int color) {
            float scale = w / p.measure(s, h, Ink.MEDIUM);
            p.text(s, x, baseline, h, Ink.MEDIUM, scale, color);
        }

        void paint(Ink p, float x, float y, float sx, float sy, int color) {
            if (type == 'c' || type == 's') {
                float t = .068f * sx;
                float bar = y - .45f * sy;
                p.line(x + .02f*sx, y, x + .135f*sx, y - .055f*sy, t, color);
                p.line(x + .135f*sx, y - .055f*sy, x + .31f*sx, y + .394f*sy, t, color);
                p.line(x + .31f*sx, y + .394f*sy, x + .511f*sx, bar, t, color);
                p.line(x + .511f*sx, bar, x + (width - .02f)*sx, bar, t, color);
                if (type == 'c') glyph(p, script, x, y - .16f*sy, .284f*sx, .53f*sy, color);
                glyph(p, body, x + .59f*sx, y + .373f*sy, (width - .70f)*sx, .965f*sy, color);
            } else if (type == 'l') {
                glyph(p, "log", x, y + .245f*sy, 1.25f*sx, .94f*sy, color);
                glyph(p, script, x + 1.26f*sx, y + .53f*sy, .37f*sx, .68f*sy, color);
                glyph(p, body, x + 1.77f*sx, y + .30f*sy, (width - 1.77f)*sx, sy, color);
            } else if (type == '^') {
                glyph(p, body, x, y + .46f*sy, (width - .42f)*sx, sy, color);
                glyph(p, script, x + (width - .38f)*sx, y - .048f*sy, .38f*sx, .64f*sy, color);
            } else {
                glyph(p, body, x, y + .354f*sy, width*sx, sy, color);
            }
        }
    }
}
