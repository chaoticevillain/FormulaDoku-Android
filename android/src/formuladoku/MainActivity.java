package formuladoku;

import android.app.Activity;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Canvas;
import android.os.Build;
import android.os.Bundle;
import android.os.SystemClock;
import android.util.Base64;
import android.view.MotionEvent;
import android.view.View;

public final class MainActivity extends Activity {
    private GameView view;

    @Override public void onCreate(Bundle state) {
        super.onCreate(state);
        if (Build.VERSION.SDK_INT >= 27) {
            getWindow().setNavigationBarColor(Board.PAPER);
            getWindow().getDecorView().setSystemUiVisibility(
                    View.SYSTEM_UI_FLAG_LIGHT_NAVIGATION_BAR | View.SYSTEM_UI_FLAG_LIGHT_STATUS_BAR);
        }
        view = new GameView(this);
        setContentView(view);
    }

    @Override protected void onResume() {
        super.onResume();
        view.ui.resume(SystemClock.uptimeMillis());
        view.run();
    }

    @Override protected void onPause() {
        view.removeCallbacks(view);
        view.ui.suspend(SystemClock.uptimeMillis());
        view.update();
        super.onPause();
    }

    @Override public void onBackPressed() {
        if (view.ui.back()) {
            view.update();
            view.schedule();
        }
        else super.onBackPressed();
    }

    static final class GameView extends View implements Runnable {
        final SharedPreferences storage;
        final Play ui;

        GameView(Context context) {
            super(context);
            storage = context.getSharedPreferences("game", MODE_PRIVATE);
            byte[] data = null;
            String saved = storage.getString("progress", null);
            if (saved != null) {
                try { data = Base64.decode(saved, Base64.NO_WRAP); }
                catch (IllegalArgumentException ignored) { }
            }
            ui = new Play(data, SystemClock.uptimeMillis());
            setFocusable(true);
        }

        void update() {
            if (ui.dirty) storage.edit().putString("progress",
                    Base64.encodeToString(ui.snapshot(), Base64.NO_WRAP)).apply();
            invalidate();
        }

        @Override public void run() {
            if (ui.tick(SystemClock.uptimeMillis()) || ui.dirty) update();
            schedule();
        }

        void schedule() {
            removeCallbacks(this);
            if (ui.running && ui.page == Play.Page.GAME) {
                boolean moving = ui.wrong > 0 || ui.flashUntil > 0 || ui.hintUntil > 0 ||
                        (ui.pressed != Play.NONE && !ui.preview);
                postDelayed(this, moving ? 32 : 1000 - ui.game.elapsed % 1000);
            }
        }

        @Override protected void onSizeChanged(int w, int h, int oldW, int oldH) {
            if (w > 0 && h > 0) ui.resize(w, h);
        }

        @Override protected void onDraw(Canvas canvas) {
            super.onDraw(canvas);
            if (getWidth() == 0 || getHeight() == 0) return;
            AndroidInk ink = new AndroidInk(canvas);
            ui.draw(ink, getWidth(), getHeight());
            ink.finish();
        }

        @Override public boolean onTouchEvent(MotionEvent event) {
            float x = event.getX(), y = event.getY();
            ui.tick(SystemClock.uptimeMillis());
            switch (event.getActionMasked()) {
                case MotionEvent.ACTION_DOWN: ui.down(x, y); break;
                case MotionEvent.ACTION_MOVE: ui.move(x, y); break;
                case MotionEvent.ACTION_UP:
                    ui.up(x, y);
                    performClick();
                    break;
                case MotionEvent.ACTION_CANCEL:
                case MotionEvent.ACTION_POINTER_DOWN:
                    ui.cancel();
                    break;
            }
            update();
            schedule();
            return true;
        }

        @Override public boolean performClick() {
            super.performClick();
            return true;
        }
    }
}
