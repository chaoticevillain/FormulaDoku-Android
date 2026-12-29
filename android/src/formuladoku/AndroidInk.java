package formuladoku;

import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;

final class AndroidInk extends Ink {
    private static final Typeface[] FONTS = {Typeface.DEFAULT,
            Typeface.create("sans-serif-medium", Typeface.NORMAL), Typeface.DEFAULT_BOLD};
    private final Paint brush = new Paint(Paint.ANTI_ALIAS_FLAG | Paint.SUBPIXEL_TEXT_FLAG);
    private final Canvas canvas;

    AndroidInk(Canvas canvas) {
        this.canvas = canvas;
        brush.setStrokeCap(Paint.Cap.ROUND);
        brush.setHinting(Paint.HINTING_OFF);
        canvas.save();
    }

    void setTransform(float x, float y, float scale) {
        canvas.restore();
        canvas.save();
        canvas.translate(x, y);
        canvas.scale(scale, scale);
    }

    void finish() { canvas.restore(); }

    void fill(float x, float y, float w, float h, float radius, int color) {
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(color);
        if (radius == 0) canvas.drawRect(x, y, x + w, y + h, brush);
        else canvas.drawRoundRect(x, y, x + w, y + h, radius, radius, brush);
    }

    void outline(float x, float y, float w, float h, float radius, float stroke, int color) {
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(stroke);
        brush.setColor(color);
        canvas.drawRoundRect(x, y, x + w, y + h, radius, radius, brush);
    }

    void line(float x, float y, float x2, float y2, float stroke, int color) {
        brush.setStyle(Paint.Style.STROKE);
        brush.setStrokeWidth(stroke);
        brush.setColor(color);
        canvas.drawLine(x, y, x2, y2, brush);
    }

    float measure(String text, float size, int weight) {
        brush.setTypeface(FONTS[weight]);
        brush.setTextScaleX(1);
        brush.setTextSize(size);
        return brush.measureText(text);
    }

    void text(String text, float x, float baseline, float size, int weight, float scaleX, int color) {
        brush.setStyle(Paint.Style.FILL);
        brush.setColor(color);
        brush.setTypeface(FONTS[weight]);
        brush.setTextSize(size);
        brush.setTextScaleX(scaleX);
        canvas.drawText(text, x, baseline, brush);
    }
}
