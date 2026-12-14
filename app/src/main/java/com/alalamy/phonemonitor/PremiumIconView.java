package com.alalamy.phonemonitor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.view.View;

/** Crisp, scalable line icons drawn natively so they stay sharp on every screen density. */
public final class PremiumIconView extends View {
    private final String kind;
    private final int color;
    private final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path path = new Path();
    private final RectF rect = new RectF();

    public PremiumIconView(Context context, String kind, int color) {
        super(context);
        this.kind = kind;
        this.color = color;
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        p.setColor(color);
        p.setStyle(Paint.Style.STROKE);
        p.setStrokeWidth(2.35f);
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setStrokeJoin(Paint.Join.ROUND);
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        float s = Math.min(getWidth(), getHeight()) / 32f;
        canvas.save();
        canvas.translate((getWidth() - 32f*s)/2f, (getHeight() - 32f*s)/2f);
        canvas.scale(s, s);
        switch (kind) {
            case "clean": drawClean(canvas); break;
            case "battery": drawBattery(canvas); break;
            case "files": drawFiles(canvas); break;
            case "apps": drawApps(canvas); break;
            case "tests": drawTests(canvas); break;
            case "wifi": drawWifi(canvas); break;
            case "ram": drawRam(canvas); break;
            case "report": drawReport(canvas); break;
            case "guard": drawGuard(canvas); break;\n            case "airpods": drawAirPods(canvas); break;
            default: drawPhone(canvas);
        }
        canvas.restore();
    }

    private void line(Canvas c, float x1,float y1,float x2,float y2) { c.drawLine(x1,y1,x2,y2,p); }
    private void round(Canvas c,float l,float t,float r,float b,float rad) { rect.set(l,t,r,b); c.drawRoundRect(rect,rad,rad,p); }
    private void circle(Canvas c,float x,float y,float r) { c.drawCircle(x,y,r,p); }
    private void drawClean(Canvas c) {
        line(c,10,5,23,19); line(c,8,7,6,9); line(c,12,3,10,5);
        path.reset(); path.moveTo(18,21); path.lineTo(26,13); path.lineTo(29,16); path.lineTo(21,24); path.close(); c.drawPath(path,p);
        line(c,18,23,21,26); line(c,15,26,18,29); line(c,21,26,24,29);
    }
    private void drawBattery(Canvas c) {
        round(c,5,9,27,25,3); line(c,27,14,29,14); line(c,27,20,29,20);
        path.reset(); path.moveTo(18,11); path.lineTo(12,18); path.lineTo(17,18); path.lineTo(14,23); path.lineTo(22,15); path.lineTo(17,15); path.close(); c.drawPath(path,p);
    }
    private void drawFiles(Canvas c) {
        path.reset(); path.moveTo(4,10); path.lineTo(13,10); path.lineTo(16,13); path.lineTo(28,13); path.quadTo(29,13,29,15); path.lineTo(27,25); path.quadTo(27,27,25,27); path.lineTo(6,27); path.quadTo(4,27,4,25); path.close(); c.drawPath(path,p);
        line(c,5,15,28,15);
    }
    private void drawApps(Canvas c) {
        round(c,5,5,14,14,2); round(c,18,5,27,14,2); round(c,5,18,14,27,2); round(c,18,18,27,27,2);
    }
    private void drawTests(Canvas c) {
        round(c,4,6,28,26,3); circle(c,20,12,2.5f);
        path.reset(); path.moveTo(7,23); path.lineTo(13,16); path.lineTo(18,21); path.lineTo(21,18); path.lineTo(26,24); c.drawPath(path,p);
    }
    private void drawWifi(Canvas c) {
        path.reset(); path.moveTo(4,12); path.cubicTo(11,5,21,5,28,12); c.drawPath(path,p);
        path.reset(); path.moveTo(8,17); path.cubicTo(13,12,19,12,24,17); c.drawPath(path,p);
        path.reset(); path.moveTo(12,22); path.cubicTo(15,19,17,19,20,22); c.drawPath(path,p);
        p.setStyle(Paint.Style.FILL); circle(c,16,26,1.6f); p.setStyle(Paint.Style.STROKE);
    }
    private void drawRam(Canvas c) {
        round(c,8,8,24,24,3);
        for(int i=0;i<4;i++){ float x=10+i*4.0f; line(c,x,5,x,8); line(c,x,24,x,27); }
        line(c,5,11,8,11); line(c,5,16,8,16); line(c,5,21,8,21);
        line(c,24,11,27,11); line(c,24,16,27,16); line(c,24,21,27,21);
        line(c,12,13,20,13); line(c,12,18,18,18);
    }
    private void drawReport(Canvas c) {
        line(c,5,27,27,27); line(c,7,24,7,18); line(c,13,24,13,12); line(c,19,24,19,16); line(c,25,24,25,7);
        path.reset(); path.moveTo(6,13); path.lineTo(13,8); path.lineTo(19,11); path.lineTo(26,4); c.drawPath(path,p);
    }
    private void drawGuard(Canvas c) {
        path.reset(); path.moveTo(16,3); path.lineTo(27,7); path.lineTo(26,18);
        path.cubicTo(25,24,20,28,16,30); path.cubicTo(12,28,7,24,6,18);
        path.lineTo(5,7); path.close(); c.drawPath(path,p);
        path.reset(); path.moveTo(11,16); path.lineTo(14,19); path.lineTo(21,12); c.drawPath(path,p);
    }
    private void drawAirPods(Canvas c) {\n        round(c,8,4,24,17,5);\n        round(c,11,7,21,14,3);\n        path.reset(); path.moveTo(10,15); path.lineTo(10,23); path.quadTo(10,27,13,27); path.lineTo(13,20); c.drawPath(path,p);\n        path.reset(); path.moveTo(22,15); path.lineTo(22,23); path.quadTo(22,27,19,27); path.lineTo(19,20); c.drawPath(path,p);\n    }\n    private void drawPhone(Canvas c) {
        round(c,9,3,23,29,3.5f); line(c,13,7,19,7); line(c,14,25,18,25);
    }
}