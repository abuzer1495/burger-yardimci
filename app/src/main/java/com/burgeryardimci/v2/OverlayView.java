package com.burgeryardimci.v2;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Oyunun üstüne hamle oklarını çizer. Dokunmaları geçirir. */
public final class OverlayView extends View {
    public static final class Arrow {
        float x1, y1, x2, y2, tileW;
        RectF a, b;
        String label;
        boolean primary;
    }

    private Arrow best, second;
    private String status;
    private final Paint line = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint frame = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint text = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint pill = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int[] loc = new int[2];

    public OverlayView(Context c) {
        super(c);
        line.setStyle(Paint.Style.STROKE);
        line.setStrokeCap(Paint.Cap.ROUND);
        line.setStrokeJoin(Paint.Join.ROUND);
        frame.setStyle(Paint.Style.STROKE);
        text.setColor(Color.WHITE);
        text.setFakeBoldText(true);
        pill.setColor(0xCC000000);
    }

    public void show(Arrow best, Arrow second, String status) {
        this.best = best; this.second = second; this.status = status;
        invalidate();
    }

    public void clear(String status) { show(null, null, status); }

    @Override protected void onDraw(Canvas cv) {
        getLocationOnScreen(loc);
        cv.save();
        cv.translate(-loc[0], -loc[1]); // ekran koordinatı -> görünüm koordinatı
        if (second != null) drawArrow(cv, second, 0xAA29B6F6);
        if (best != null) drawArrow(cv, best, 0xFF00E676);
        cv.restore();
        if (status != null) {
            float ts = getWidth() * 0.035f;
            text.setTextSize(ts);
            float tw = text.measureText(status);
            float x = (getWidth() - tw) / 2f, y = getHeight() * 0.06f;
            cv.drawRoundRect(new RectF(x - ts * 0.6f, y - ts * 1.1f, x + tw + ts * 0.6f, y + ts * 0.45f), ts, ts, pill);
            cv.drawText(status, x, y, text);
        }
    }

    private void drawArrow(Canvas cv, Arrow a, int color) {
        float w = a.tileW;
        frame.setColor(color);
        frame.setStrokeWidth(w * 0.07f);
        cv.drawRoundRect(a.a, w * 0.12f, w * 0.12f, frame);
        cv.drawRoundRect(a.b, w * 0.12f, w * 0.12f, frame);
        // gölge + renkli çizgi
        float sw = w * (a.primary ? 0.13f : 0.09f);
        line.setColor(0xAA000000); line.setStrokeWidth(sw * 1.6f);
        drawLineHead(cv, a, w);
        line.setColor(color); line.setStrokeWidth(sw);
        drawLineHead(cv, a, w);
        if (a.label != null && a.primary) {
            float ts = w * 0.24f;
            text.setTextSize(ts);
            float tw = text.measureText(a.label);
            float lx = Math.min(a.x1, a.x2) + Math.abs(a.x2 - a.x1) / 2f - tw / 2f;
            float ly = Math.min(a.a.top, a.b.top) - ts * 0.4f;
            cv.drawRoundRect(new RectF(lx - ts * 0.4f, ly - ts, lx + tw + ts * 0.4f, ly + ts * 0.3f), ts * 0.5f, ts * 0.5f, pill);
            cv.drawText(a.label, lx, ly, text);
        }
    }

    private void drawLineHead(Canvas cv, Arrow a, float w) {
        // kaydırılacak taşın ortasından, hedefin ortasına
        float dx = a.x2 - a.x1, dy = a.y2 - a.y1;
        float len = (float) Math.sqrt(dx * dx + dy * dy);
        float ux = dx / len, uy = dy / len;
        float sx = a.x1 - ux * w * 0.15f, sy = a.y1 - uy * w * 0.15f;
        float ex = a.x2 + ux * w * 0.15f, ey = a.y2 + uy * w * 0.15f;
        cv.drawLine(sx, sy, ex, ey, line);
        float hs = w * 0.35f;
        Path p = new Path();
        p.moveTo(ex - ux * hs - uy * hs * 0.7f, ey - uy * hs + ux * hs * 0.7f);
        p.lineTo(ex, ey);
        p.lineTo(ex - ux * hs + uy * hs * 0.7f, ey - uy * hs - ux * hs * 0.7f);
        cv.drawPath(p, line);
        cv.drawCircle(sx, sy, line.getStrokeWidth() * 0.6f, line);
    }
}
