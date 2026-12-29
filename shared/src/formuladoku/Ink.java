package formuladoku;

/** Drawing primitives shared by the Java2D and Android Canvas adapters. */
abstract class Ink {
    static final int REGULAR = 0, MEDIUM = 1, BOLD = 2;
    abstract void setTransform(float x, float y, float scale);
    abstract void fill(float x, float y, float width, float height, float radius, int color);
    abstract void outline(float x, float y, float width, float height, float radius, float stroke, int color);
    abstract void line(float x, float y, float x2, float y2, float stroke, int color);
    abstract float measure(String text, float size, int weight);
    abstract void text(String text, float x, float baseline, float size, int weight, float scaleX, int color);

    final void center(String text, float cx, float cy, float size, int weight, int color) {
        text(text, cx - measure(text, size, weight) / 2, cy + size * .34f, size, weight, 1, color);
    }

    final void dot(float x, float y, float radius, int color) {
        fill(x - radius, y - radius, radius * 2, radius * 2, radius, color);
    }
}
