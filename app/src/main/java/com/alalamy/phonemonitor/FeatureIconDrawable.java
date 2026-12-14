package com.alalamy.phonemonitor;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.Rect;
import android.graphics.drawable.Drawable;

/** Small, self-contained vector-style icons for each app feature. */
final class FeatureIconDrawable extends Drawable {
    private final String type;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final int color;

    FeatureIconDrawable(String type, int color) {
        this.type = type;
        this.color = color;
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(3.2f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    private void line(Canvas c, float x1, float y1, float x2, float y2) { c.drawLine(x1,y1,x2,y2,p); }
    private void circle(Canvas c, float x, float y, float r) { c.drawCircle(x,y,r,p); }
    private void rect(Canvas c, float l,float t,float r,float b,float radius) { c.drawRoundRect(l,t,r,b,radius,radius,p); }
    private void path(Canvas c, float... xy) {
        Path v = new Path(); v.moveTo(xy[0],xy[1]);
        for (int i=2;i<xy.length;i+=2) v.lineTo(xy[i],xy[i+1]);
        c.drawPath(v,p);
    }

    @Override public void draw(Canvas canvas) {
        Rect b=getBounds();
        if (b.width()<=0 || b.height()<=0) return;
        int save=canvas.save();
        canvas.translate(b.left,b.top);
        canvas.scale(b.width()/48f,b.height()/48f);
        p.setColor(color);
        switch(type) {
            case "home":
                path(canvas,5,22,24,7,43,22); rect(canvas,11,21,37,42,2);
                rect(canvas,20,29,28,42,1); break;
            case "device":
                rect(canvas,13,3,35,45,5); line(canvas,19,8,29,8); circle(canvas,24,39,1); break;
            case "network":
                circle(canvas,24,24,3); path(canvas,7,17,7,12,12,7,17,7); path(canvas,31,7,36,7,41,12,41,17);
                path(canvas,7,31,7,36,12,41,17,41); path(canvas,31,41,36,41,41,36,41,31);
                line(canvas,24,8,24,16); line(canvas,24,32,24,40); break;
            case "usage":
                line(canvas,8,40,8,8); line(canvas,8,40,42,40); rect(canvas,13,25,19,39,1);
                rect(canvas,22,17,28,39,1); rect(canvas,31,9,37,39,1); break;
            case "cleaner":
                path(canvas,8,35,18,25,25,31,40,12); line(canvas,33,12,40,12); line(canvas,40,12,40,19);
                circle(canvas,13,12,4); line(canvas,13,3,13,6); line(canvas,4,12,7,12); break;
            case "diagnostics":
                path(canvas,24,5,39,11,37,29,24,42,11,29,9,11,24,5); 
                path(canvas,16,24,21,29,32,17); break;
            case "tests":
                rect(canvas,5,7,43,41,5); path(canvas,12,24,20,32,36,15); break;
            case "earbuds":
                path(canvas,12,28,8,24,8,14,13,8,18,10,20,15,20,29);
                path(canvas,36,28,40,24,40,14,35,8,30,10,28,15,28,29);
                rect(canvas,16,27,22,40,3); rect(canvas,26,27,32,40,3); break;
            case "storage":
                rect(canvas,6,9,42,39,4); line(canvas,6,18,42,18); rect(canvas,29,24,37,33,2); break;
            case "battery":
                rect(canvas,7,13,39,36,4); rect(canvas,39,20,43,29,1); path(canvas,25,16,18,26,25,26,21,33,31,22,24,22); break;
            case "wifi-security":
                path(canvas,5,18,11,13,18,9,24,8,30,9,37,13,43,18);
                path(canvas,13,26,18,22,24,20,30,22,35,26);
                path(canvas,20,34,24,31,28,34); circle(canvas,24,40,1.5f);
                path(canvas,24,2,38,8,36,25,24,44,12,25,10,8,24,2);
                path(canvas,18,23,22,27,30,18); break;
            case "wifi":
                path(canvas,5,18,11,13,18,9,24,8,30,9,37,13,43,18);
                path(canvas,13,26,18,22,24,20,30,22,35,26); path(canvas,20,34,24,31,28,34); circle(canvas,24,40,1.5f); break;
            case "mobile":
                rect(canvas,12,4,36,44,5); line(canvas,18,10,30,10); line(canvas,19,38,29,38); break;
            case "speed":
                path(canvas,7,34,7,27,10,19,16,13,24,11,32,13,38,19,41,27,41,34);
                line(canvas,24,28,34,19); circle(canvas,24,28,3); line(canvas,12,35,36,35); break;
            default:
                circle(canvas,24,24,17); circle(canvas,24,24,7);
        }
        canvas.restoreToCount(save);
    }
    @Override public void setAlpha(int alpha) { p.setAlpha(alpha); invalidateSelf(); }
    @Override public void setColorFilter(android.graphics.ColorFilter filter) { p.setColorFilter(filter); invalidateSelf(); }
    @Override public int getOpacity() { return android.graphics.PixelFormat.TRANSLUCENT; }
}