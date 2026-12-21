package com.minimal.launcher;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;

/** Vertical scroll wheel: a ruler of ticks with a thumb that shows the current letter. */
public class WheelView extends View {

    public interface Listener {
        void onDrag(float progress);

        void onEnd();
    }

    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint fillPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final RectF rect = new RectF();
    private final float d;

    private int lineColor = 0x66FFFFFF;
    private int accent = 0xFFFFFFFF;
    private int onAccent = 0xFF000000;
    private float progress = 0f;
    private boolean dragging = false;
    private String label = "";
    private Listener listener;

    public WheelView(Context c) {
        super(c);
        d = c.getResources().getDisplayMetrics().density;
        linePaint.setStyle(Paint.Style.STROKE);
        linePaint.setStrokeCap(Paint.Cap.ROUND);
        linePaint.setStrokeWidth(1.6f * d);
        textPaint.setTextAlign(Paint.Align.CENTER);
        textPaint.setTextSize(15f * d);
        textPaint.setFakeBoldText(true);
    }

    public void setColors(int line, int accent, int onAccent) {
        this.lineColor = line;
        this.accent = accent;
        this.onAccent = onAccent;
        invalidate();
    }

    public void setListener(Listener l) {
        listener = l;
    }

    public void setProgress(float p) {
        if (dragging) return;
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
    }

    public void setLabel(String s) {
        label = s == null ? "" : s;
        invalidate();
    }

    private float top() {
        return 24f * d;
    }

    private float bottom() {
        return getHeight() - 24f * d;
    }

    private float thumbY() {
        return top() + (bottom() - top()) * progress;
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getAction()) {
            case MotionEvent.ACTION_DOWN:
                dragging = true;
                if (getParent() != null) getParent().requestDisallowInterceptTouchEvent(true);
                update(e.getY());
                return true;
            case MotionEvent.ACTION_MOVE:
                update(e.getY());
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                invalidate();
                if (listener != null) listener.onEnd();
                return true;
            default:
                return super.onTouchEvent(e);
        }
    }

    private void update(float y) {
        float span = bottom() - top();
        if (span <= 0) return;
        float p = (y - top()) / span;
        progress = Math.max(0f, Math.min(1f, p));
        invalidate();
        if (listener != null) listener.onDrag(progress);
    }

    @Override
    protected void onDraw(Canvas c) {
        float w = getWidth();
        float ty = thumbY();
        float edge = w - 7f * d;
        float step = 9f * d;
        int i = 0;
        for (float y = top(); y <= bottom() + 0.5f; y += step, i++) {
            float boost = 0f;
            if (dragging) {
                boost = Math.max(0f, 1f - Math.abs(y - ty) / (70f * d));
            }
            float len = 5f * d + (i % 5 == 0 ? 4f * d : 0f) + boost * 11f * d;
            linePaint.setColor(lineColor);
            c.drawLine(edge - len, y, edge, y, linePaint);
        }
        if (dragging) {
            float r = 15f * d;
            float cx = w - 17f * d;
            fillPaint.setColor(accent);
            c.drawCircle(cx, ty, r, fillPaint);
            textPaint.setColor(onAccent);
            Paint.FontMetrics fm = textPaint.getFontMetrics();
            c.drawText(label, cx, ty - (fm.ascent + fm.descent) / 2f, textPaint);
        } else {
            fillPaint.setColor(accent);
            fillPaint.setAlpha(210);
            rect.set(edge - 20f * d, ty - 2f * d, edge, ty + 2f * d);
            c.drawRoundRect(rect, 2f * d, 2f * d, fillPaint);
        }
    }
}
