package com.alalamy.phonemonitor;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.graphics.drawable.GradientDrawable;
import android.view.View;

/** Original compact geometric icon set for the next-generation dashboard. */
final class NextGenIconView extends View {
    private final String key; private final int tint; private final Paint p=new Paint(3); private final Path path=new Path(); private final RectF r=new RectF();
    NextGenIconView(Context c,String key,int tint){super(c);this.key=key;this.tint=tint;}
    protected void onDraw(Canvas c){super.onDraw(c);float s=Math.min(getWidth(),getHeight())/56f;c.save();c.translate((getWidth()-56*s)/2,(getHeight()-56*s)/2);c.scale(s,s);
        p.setColor(tint);p.setStyle(Paint.Style.STROKE);p.setStrokeWidth(2.7f);p.setStrokeCap(Paint.Cap.ROUND);p.setStrokeJoin(Paint.Join.ROUND);
        c.drawRoundRect(2,2,54,54,15,15,p);
        switch(key){
            case "clean": line(c,17,37,37,17);line(c,31,15,42,26);line(c,14,40,21,47);line(c,35,39,43,47);break;
            case "device": c.drawRoundRect(19,9,37,47,5,5,p);line(c,24,15,32,15);c.drawCircle(28,41,1.5f,p);break;
            case "transfer": line(c,12,20,43,20);line(c,36,13,43,20);line(c,36,27,43,20);line(c,44,36,13,36);line(c,20,29,13,36);line(c,20,43,13,36);break;
            case "wifi": path.reset();path.moveTo(10,21);path.cubicTo(20,10,36,10,46,21);c.drawPath(path,p);path.reset();path.moveTo(17,29);path.cubicTo(23,22,33,22,39,29);c.drawPath(path,p);path.reset();path.moveTo(23,37);path.quadTo(28,32,33,37);c.drawPath(path,p);c.drawCircle(28,43,2,p);break;
            case "bluetooth": path.reset();path.moveTo(28,9);path.lineTo(40,20);path.lineTo(19,38);path.moveTo(28,9);path.lineTo(28,47);path.lineTo(40,36);path.lineTo(19,18);c.drawPath(path,p);break;
            case "files": path.reset();path.moveTo(12,20);path.lineTo(24,20);path.lineTo(29,25);path.lineTo(44,25);path.lineTo(44,43);path.lineTo(12,43);path.close();c.drawPath(path,p);break;
            case "apps": for(int y=16;y<=32;y+=16)for(int x=16;x<=32;x+=16)c.drawRoundRect(x,y,x+9,y+9,2,2,p);break;
            case "memory": c.drawRoundRect(17,17,39,39,4,4,p);for(int i=0;i<4;i++){line(c,20+i*5,11,20+i*5,17);line(c,20+i*5,39,20+i*5,45);}line(c,11,22,17,22);line(c,11,33,17,33);line(c,39,22,45,22);line(c,39,33,45,33);break;
            case "tests": c.drawRoundRect(11,13,45,43,5,5,p);path.reset();path.moveTo(16,34);path.lineTo(23,26);path.lineTo(29,32);path.lineTo(39,20);c.drawPath(path,p);break;
            case "security": path.reset();path.moveTo(28,9);path.lineTo(43,15);path.lineTo(41,32);path.quadTo(38,42,28,47);path.quadTo(18,42,15,32);path.lineTo(13,15);path.close();c.drawPath(path,p);path.reset();path.moveTo(21,28);path.lineTo(26,33);path.lineTo(36,22);c.drawPath(path,p);break;
        }c.restore();}
    private void line(Canvas c,float x,float y,float x2,float y2){c.drawLine(x,y,x2,y2,p);}
}
