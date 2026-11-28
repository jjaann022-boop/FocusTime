package com.example.focustime;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.os.SystemClock;
import android.view.View;
import java.util.Random;

/** Original intro: the app name is built from falling 3D blocks. */
final class IntroView extends View {
    static final int DURATION = 3800;
    private static final String[] WORDS = {"FOCUS", "TIME"};
    private static final String LETTERS = "FOCUSTIME";
    // 5 x 7 block letters, in the same order as LETTERS.
    private static final String[][] FONT = {
        {"11111", "10000", "10000", "11110", "10000", "10000", "10000"},
        {"01110", "10001", "10001", "10001", "10001", "10001", "01110"},
        {"01111", "10000", "10000", "10000", "10000", "10000", "01111"},
        {"10001", "10001", "10001", "10001", "10001", "10001", "01110"},
        {"01111", "10000", "10000", "01110", "00001", "00001", "11110"},
        {"11111", "00100", "00100", "00100", "00100", "00100", "00100"},
        {"11111", "00100", "00100", "00100", "00100", "00100", "11111"},
        {"10001", "11011", "10101", "10101", "10001", "10001", "10001"},
        {"11111", "10000", "10000", "11110", "10000", "10000", "11111"},
    };
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private long started;

    IntroView(Context context) {
        super(context);
        setBackgroundColor(0xFF070B24);
        setClickable(true);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        if (started == 0) started = SystemClock.uptimeMillis();
        long time = SystemClock.uptimeMillis() - started;
        // "FOCUS" is the widest word: 5 letters of 5 blocks plus 4 gaps.
        float s = Math.min(getWidth() * 0.86f / 29f, getHeight() / 28f);
        float top = getHeight() / 2f - s * 9;
        Random random = new Random(7);
        for (int w = 0; w < WORDS.length; w++) {
            String word = WORDS[w];
            float left = (getWidth() - s * (word.length() * 6 - 1)) / 2f;
            for (int n = 0; n < word.length(); n++) {
                String[] rows = FONT[LETTERS.indexOf(word.charAt(n))];
                for (int row = 6; row >= 0; row--) {
                    for (int col = 0; col < 5; col++) {
                        if (rows[row].charAt(col) != '1') continue;
                        // Lower rows land first, so the letters are built upwards.
                        long delay = w * 600 + (6 - row) * 110 + random.nextInt(350);
                        float p = Math.max(0f, Math.min(1f, (time - delay) / 450f));
                        if (p == 0f) continue;
                        float x = left + (n * 6 + col) * s;
                        float y = top + (w * 9 + row) * s - (1 - p * p) * getHeight() * 0.7f;
                        block(canvas, x, y, s, w == 0 ? 0xFFF4F5FF : 0xFFFFC52E,
                                w == 0 ? 0xFF8F9BD6 : 0xFFC77D00);
                    }
                }
            }
        }
        float fade = Math.max(0f, Math.min(1f, (time - 2300) / 500f));
        paint.setColor(0xFFA6ACC8);
        paint.setAlpha((int) (255 * fade));
        paint.setTextAlign(Paint.Align.CENTER);
        paint.setTextSize(s * 1.7f);
        canvas.drawText("Study now. Enjoy later.", getWidth() / 2f, top + s * 20, paint);
        paint.setAlpha(255);
        if (time < DURATION) postInvalidateOnAnimation();
    }

    private void block(Canvas canvas, float x, float y, float s, int face, int side) {
        float depth = s * 0.28f;
        paint.setColor(side);
        canvas.drawRect(x + depth, y + depth, x + s + depth, y + s + depth, paint);
        paint.setColor(face);
        canvas.drawRect(x, y, x + s * 0.94f, y + s * 0.94f, paint);
    }
}
