package dev.glyphwidgets;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Typeface;
import android.view.View;

/** Original, illustrative samples. No sensor, media or calendar access in the gallery. */
final class CatalogArt extends View {
    private static final int PAPER=0xfff2f1ec, MID=0xffa4a4a1, INK=0xff0a0a0a,
            TRACK=0xff303030, RED=0xffed3038;
    private static final String[] GLYPHS={
        "01110100011000110001100011000101110","00100011000010000100001000010001110",
        "01110100010000100010001000100011111","11110000010000101110000010000111110",
        "00010001100101010010111110001000010","11111100001111000001000011000101110",
        "00110010001000011110100011000101110","11111000010001000100010000100001000",
        "01110100011000101110100011000101110","01110100011000101111000010001001100"
    };
    private final Paint p=new Paint(Paint.ANTI_ALIAS_FLAG);
    private final String kind;

    static View create(Context c,String kind){return new CatalogArt(c,kind);}
    private CatalogArt(Context c,String kind){
        super(c);
        this.kind=kind;
        p.setStrokeCap(Paint.Cap.ROUND);
        p.setTextAlign(Paint.Align.CENTER);
        setImportantForAccessibility(IMPORTANT_FOR_ACCESSIBILITY_NO);
    }

    private void label(Canvas c,String s,float x,float y,float size,int color){
        p.setColor(color);
        p.setTypeface(size<12?Typeface.MONOSPACE:Typeface.DEFAULT);
        p.setTextSize(size);
        c.drawText(s,x,y-(p.descent()+p.ascent())/2,p);
    }
    private void dot(Canvas c,float x,float y,float r,int color){
        p.setColor(color);
        c.drawCircle(x,y,r,p);
    }
    private void line(Canvas c,float x,float y,float a,float b,float w,int color){
        p.setColor(color);
        p.setStrokeWidth(w);
        c.drawLine(x,y,a,b,p);
    }
    private void digits(Canvas c,String s,float x,float y,float pitch){
        float width=0;
        for(int i=0;i<s.length();i++)width+=s.charAt(i)==':'?2:6;
        x-=(width-2)*pitch/2;
        for(int i=0;i<s.length();i++){
            char ch=s.charAt(i);
            if(ch==':'){
                dot(c,x,y-pitch*1.6f,pitch*.45f,RED);
                dot(c,x,y+pitch*1.6f,pitch*.45f,RED);
                x+=2*pitch;
                continue;
            }
            String mask=GLYPHS[ch-'0'];
            for(int j=0;j<35;j++)if(mask.charAt(j)=='1')
                dot(c,x+j%5*pitch,y+(j/5-3)*pitch,pitch*.4f,PAPER);
            x+=6*pitch;
        }
    }
    private void keys(Canvas c,String left,String center,String right){
        for(int i=0;i<3;i++){
            int x=54+i*64;
            p.setColor(i==1?RED:TRACK);
            c.drawRoundRect(x-28,62,x+28,91,15,15,p);
            label(c,i==0?left:i==1?center:right,x,76,i==1?14:13,PAPER);
        }
    }
    private void dial(Canvas c,boolean battery){
        c.save();
        c.translate(118,54);
        for(int i=0;i<60;i++){
            boolean tick=i%5==0;
            if(battery)line(c,0,-40,0,-34,2.1f,i<46?PAPER:TRACK);
            else if(tick)line(c,0,-40,0,-36,2.6f,i==0?RED:PAPER);
            else dot(c,0,-39,.85f,MID);
            c.rotate(6);
        }
        if(battery){
            label(c,"76%",0,0,20,PAPER);
            dot(c,0,17,2,RED);
        }else{
            line(c,0,0,-17,-10,5,PAPER);
            line(c,-3,2,27,-16,3,RED);
            dot(c,0,0,3,RED);
        }
        c.restore();
    }
    @Override protected void onDraw(Canvas c){
        super.onDraw(c);
        float scale=Math.min(getWidth()/236f,getHeight()/108f);
        c.save();
        c.translate((getWidth()-236*scale)/2,(getHeight()-108*scale)/2);
        c.scale(scale,scale);
        p.setColor(INK);
        c.drawRoundRect(2,3,234,105,24,24,p);
        switch(kind){
            case "orbit": case "battery":
                dial(c,kind.equals("battery")); break;
            case "clock":
                digits(c,"10:08",118,43,6);
                label(c,"СРЕДА  /  16 ОКТ",118,83,10,MID); break;
            case "metro":
                label(c,"10:08",118,43,53,PAPER);
                label(c,"СРЕДА  /  16 ОКТ",118,83,10,MID); break;
            case "world":
                label(c,"МОСКВА",66,29,10,MID); label(c,"10:08",166,29,16,PAPER);
                label(c,"ЛОНДОН",66,54,10,MID); label(c,"08:08",166,54,16,PAPER);
                label(c,"ТОКИО",66,79,10,MID); label(c,"16:08",166,79,16,PAPER);
                dot(c,116,29,2.5f,RED); break;
            case "weather":
                dot(c,62,43,20,RED);
                dot(c,46,60,11,PAPER);dot(c,66,54,17,PAPER);dot(c,84,60,11,PAPER);
                line(c,46,66,84,66,10,PAPER);
                label(c,"18°",155,42,38,PAPER); label(c,"↑ 21°   ↓ 12°",155,76,10,MID); break;
            case "life":
                for(int i=0;i<96;i++)dot(c,43+i%16*10,20+i/16*9,2.9f,i<60?PAPER:i==60?RED:TRACK);
                label(c,"ДЕНЬ  /  63%",118,85,10,MID); break;
            case "steps": case "battery_bars": case "screen":
                boolean steps=kind.equals("steps"),screen=kind.equals("screen");
                label(c,steps?"6 240":screen?"2 ч 14 м":"76%",118,40,31,PAPER);
                for(int i=0;i<32;i++){
                    float h=screen?3+(i*19%13):7;
                    line(c,40+i*5,80,40+i*5,80-h*1.45f,2.8f,i<25?RED:TRACK);
                }
                break;
            case "timer": case "stopwatch":
                digits(c,kind.equals("timer")?"04:38":"01:24",118,34,4.4f);
                keys(c,"↺","Ⅱ",kind.equals("timer")?"+1м":"⚑"); break;
            case "volume": case "counter": case "water":
                boolean volume=kind.equals("volume"),water=kind.equals("water");
                label(c,volume?"65%":water?"5 / 8":"24",118,33,30,PAPER);
                keys(c,"−",volume?"Ⅱ":"+",volume?"+":"↺"); break;
            case "media":
                for(int i=0;i<9;i++){
                    int h=4+(i*7%11);
                    line(c,29+i*4,34-h,29+i*4,34+h,2.5f,RED);
                }
                label(c,"Night Drive",137,27,17,PAPER);
                label(c,"STEREO",137,46,9,MID);
                keys(c,"|◀","Ⅱ","▶|"); break;
            case "quick":
                label(c,"БЫСТРЫЕ ДЕЙСТВИЯ",118,33,11,PAPER);
                keys(c,"Wi-Fi","BT","Экран"); break;
            case "calendar":
                label(c,"СР",51,30,11,RED);label(c,"16",51,62,35,PAPER);
                line(c,85,25,85,83,1,TRACK);
                label(c,"Встреча",152,43,19,PAPER);label(c,"14:30",152,67,11,MID); break;
            case "folder":
                for(int i=0;i<4;i++){
                    int x=52+i*44;
                    dot(c,x,54,18,i==1?RED:TRACK);
                    label(c,new String[]{"✉","▶","✦","◉"}[i],x,54,17,PAPER);
                }
                break;
            default:
                boolean quote=kind.equals("quote");
                label(c,quote?"«":"✎",40,37,26,RED);
                label(c,quote?"Меньше шума,":"Забрать заказ",132,41,17,PAPER);
                label(c,quote?"больше смысла.":"после работы",132,65,17,PAPER);
        }
        c.restore();
    }
}
