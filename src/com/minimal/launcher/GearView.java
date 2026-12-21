package com.minimal.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.view.View;

public class GearView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);

    public GearView(Context c) {
        super(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        setClickable(true);
    }

    public void setColor(int color) {
        p.setColor(color);
        invalidate();
    }

    @Override
    protected void onDraw(Canvas c) {
        float cx = getWidth() / 2f;
        float cy = getHeight() / 2f;
        float R = Math.min(getWidth(), getHeight()) / 2f;
        p.setStrokeWidth(R * 0.12f);
        c.drawCircle(cx, cy, R * 0.34f, p);
        p.setStrokeWidth(R * 0.15f);
        for (int i = 0; i < 8; i++) {
            double a = Math.PI * 2 * i / 8;
            float cs = (float) Math.cos(a);
            float sn = (float) Math.sin(a);
            c.drawLine(cx + cs * R * 0.47f, cy + sn * R * 0.47f,
                    cx + cs * R * 0.62f, cy + sn * R * 0.62f, p);
        }
    }
}
