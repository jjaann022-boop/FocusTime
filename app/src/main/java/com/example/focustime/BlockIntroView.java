package com.example.focustime;

import android.content.Context;
import android.graphics.*;
import android.os.SystemClock;
import android.view.View;
import java.util.*;

/** Intro: 3D blocks fly in one by one and build the app name. */
final class BlockIntroView extends View {
    // Our own 5x7 pixel letters.
    private static final String[][] WORDS = {
        {"11111 01110 01110 10001 01111",
         "10000 10001 10001 10001 10000",
         "10000 10001 10000 10001 10000",
         "11110 10001 10000 10001 01110",
         "10000 10001 10000 10001 00001",
         "10000 10001 10001 10001 00001",
         "10000 01110 01110 01110 11110"},
        {"11111 11111 10001 11111",
         "00100 00100 11011 10000",
         "00100 00100 10101 10000",
         "00100 00100 10101 11110",
         "00100 00100 10001 10000",
         "00100 00100 10001 10000",
         "00100 11111 10001 11111"}};

    private static final long FLIGHT = 520, SPREAD = 1500, LANDED = SPREAD + FLIGHT;

    private static final class Cube { int word, x, y; long delay; float fromX, fromY; }

    private final List<Cube> cubes = new ArrayList<>();
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private long start;

    BlockIntroView(Context c) {
        super(c);
        Random random = new Random(7);
        for (int w = 0; w < WORDS.length; w++)
            for (int y = 0; y < 7; y++) {
                String row = WORDS[w][y];
                for (int x = 0; x < row.length(); x++) {
                    if (row.charAt(x) != '1') continue;
                    Cube cube = new Cube();
                    cube.word = w;
                    cube.x = x;
                    cube.y = y;
                    cube.delay = (long) (random.nextFloat() * SPREAD);
                    cube.fromX = random.nextFloat() - 0.5f;
                    cube.fromY = random.nextFloat() - 0.5f;
                    cubes.add(cube);
                }
            }
    }

    @Override protected void onDraw(Canvas canvas) {
        if (start == 0) start = SystemClock.uptimeMillis();
        long t = SystemClock.uptimeMillis() - start;
        float width = getWidth(), height = getHeight();
        float size = Math.min(width / 34f, height / 22f);

        // Small shake when the last blocks land.
        if (t > LANDED && t < LANDED + 250) {
            float power = size * 0.35f * (1 - (t - LANDED) / 250f);
            canvas.translate((float) Math.sin(t / 12.0) * power, (float) Math.cos(t / 9.0) * power);
        }

        for (Cube cube : cubes) {
            if (t < cube.delay) continue;
            float p = Math.min(1f, (t - cube.delay) / (float) FLIGHT);
            float left = 1 - (float) Math.pow(1 - p, 3);
            int columns = WORDS[cube.word][0].length();
            float endX = (width - columns * size) / 2 + cube.x * size;
            float endY = height / 2 - size * 8.5f + cube.word * size * 9 + cube.y * size;
            // Blocks start big, as if close to the camera, then shrink into place.
            float scale = 1 + 5 * (1 - left);
            float x = endX + cube.fromX * width * 1.8f * (1 - left);
            float y = endY + cube.fromY * height * 1.4f * (1 - left);
            drawCube(canvas, x, y, size * scale, cube.word, (int) (255 * Math.min(1f, p * 3)));
        }

        // White flash after the name is built.
        if (t > LANDED && t < LANDED + 350) {
            paint.setColor(Color.argb((int) (90 * (1 - (t - LANDED) / 350f)), 255, 255, 255));
            canvas.drawRect(-width, -height, width * 2, height * 2, paint);
        }
        if (t < LANDED + 400) postInvalidateOnAnimation();
    }

    private void drawCube(Canvas canvas, float x, float y, float s, int word, int alpha) {
        float d = s * 0.38f;
        int front = word == 0 ? 0xFFF4F5FF : 0xFFFFC62E;
        int top = word == 0 ? 0xFFFFFFFF : 0xFFFFE27A;
        int side = word == 0 ? 0xFF7C83B8 : 0xFFB87E0A;
        face(canvas, top, alpha, x, y, x + d, y - d, x + s + d, y - d, x + s, y);
        face(canvas, side, alpha, x + s, y, x + s + d, y - d, x + s + d, y + s - d, x + s, y + s);
        face(canvas, front, alpha, x, y, x + s, y, x + s, y + s, x, y + s);
    }

    private void face(Canvas canvas, int color, int alpha, float... p) {
        path.reset();
        path.moveTo(p[0], p[1]);
        for (int i = 2; i < p.length; i += 2) path.lineTo(p[i], p[i + 1]);
        path.close();
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(color);
        paint.setAlpha(alpha);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.STROKE);
        paint.setStrokeWidth(1.5f);
        paint.setColor(0xFF0F1220);
        paint.setAlpha(alpha / 2);
        canvas.drawPath(path, paint);
        paint.setStyle(Paint.Style.FILL);
    }
}
