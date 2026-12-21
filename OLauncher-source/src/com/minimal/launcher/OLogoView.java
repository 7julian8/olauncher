package com.minimal.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.View;

public class OLogoView extends View {
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF r = new RectF();
    private float sweep = 360f;

    public OLogoView(Context c) {
        super(c);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setColor(0xFFEDEDED);
    }

    public void setSweep(float s) {
        sweep = s;
        invalidate();
    }

    public float getSweep() {
        return sweep;
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float h = getHeight();
        float sw = Math.min(w, h) * 0.07f;
        p.setStrokeWidth(sw);
        r.set(sw, sw, w - sw, h - sw);
        if (sweep > 0f) c.drawArc(r, -90f, sweep, false, p);
    }
}
