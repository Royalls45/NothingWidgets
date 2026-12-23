package dev.glyphwidgets;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.graphics.RectF;

final class WidgetGraphics {
    private static final int WHITE = Color.rgb(242,242,240), DIM = Color.rgb(65,65,65);
    private static Bitmap draw(Context c, int wdp, int hdp, Drawer drawer) {
        float d = c.getResources().getDisplayMetrics().density; int w=(int)(wdp*d), h=(int)(hdp*d);
        Bitmap b=Bitmap.createBitmap(w,h,Bitmap.Config.ARGB_8888); Canvas canvas=new Canvas(b); canvas.scale(d,d); drawer.draw(canvas,wdp,hdp,d); return b;
    }
    static Bitmap batteryRing(Context c,int pct,int accent,boolean light) { return draw(c,150,62,(x,w,h,d)->{ Paint p=paint(WHITE,2.5f); p.setStyle(Paint.Style.STROKE); RectF r=new RectF(w/2-24,h/2-23,w/2+24,h/2+23); p.setStrokeWidth(3); p.setColor(DIM); x.drawArc(r,-90,360,false,p); p.setColor(accent); p.setStrokeCap(Paint.Cap.ROUND); x.drawArc(r,-90,360*Math.max(0,Math.min(100,pct))/100f,false,p); p.setColor(light?Color.BLACK:WHITE); p.setStyle(Paint.Style.FILL); p.setTextAlign(Paint.Align.CENTER); p.setTextSize(15); x.drawText(pct+"%",w/2,h/2+5,p); }); }
    static Bitmap lifeDots(Context c,int progress,int accent) { return draw(c,150,62,(x,w,h,d)->{ Paint p=paint(accent,2); int n=48, cols=16, filled=progress*n/100; float gap=w/(cols+1f), top=h/4f; for(int i=0;i<n;i++) { p.setColor(i<filled?accent:DIM); x.drawCircle(gap*(i%cols+1), top*(i/cols+1), 3.2f,p); } }); }
    private static Paint paint(int color,float sw) { Paint p=new Paint(3); p.setColor(color); p.setStrokeWidth(sw); return p; }
    interface Drawer { void draw(Canvas c,int w,int h,float density); }
}
