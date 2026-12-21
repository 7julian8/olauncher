package com.minimal.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

/** Tiny drawn preview of the two layouts. type 0 = list, 1 = grid. */
public class PreviewView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private final int type;

    public PreviewView(Context c, int type) {
        super(c);
        this.type = type;
        p.setColor(0xCCEDEDED);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        if (type == 0) {
            float[] widths = {0.80f, 0.55f, 0.70f, 0.45f, 0.65f};
            float lh = h * 0.10f;
            float gap = (h - 5 * lh) / 6f;
            float x = w * 0.12f;
            for (int i = 0; i < 5; i++) {
                float y = gap + i * (lh + gap);
                r.set(x, y, x + (w * 0.76f) * widths[i], y + lh);
                c.drawRoundRect(r, lh / 2f, lh / 2f, p);
            }
        } else {
            float s = Math.min(w * 0.20f, h * 0.22f);
            float gx = (w - 3 * s) / 4f;
            float gy = (h - 3 * s) / 4f;
            for (int row = 0; row < 3; row++) {
                for (int col = 0; col < 3; col++) {
                    float x = gx + col * (s + gx);
                    float y = gy + row * (s + gy);
                    r.set(x, y, x + s, y + s);
                    c.drawRoundRect(r, s * 0.28f, s * 0.28f, p);
                }
            }
        }
    }
}
