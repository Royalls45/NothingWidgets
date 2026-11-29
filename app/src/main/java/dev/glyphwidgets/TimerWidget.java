package dev.glyphwidgets;
import android.content.Context;
import android.content.SharedPreferences;
public class TimerWidget extends GlyphWidgetProvider {
    @Override protected String kind(){return "timer";}
    static State state(Context c,int id) {
        SharedPreferences p=GlyphWidgetProvider.configs(c); boolean run=p.getBoolean("timer_running."+id,false);
        long remaining=p.getLong("timer_remaining."+id,300), end=p.getLong("timer_end."+id,0);
        if(run) remaining=Math.max(0,(end-System.currentTimeMillis()+999)/1000);
        if(run && remaining==0) { p.edit().putBoolean("timer_running."+id,false).putLong("timer_remaining."+id,0).apply(); run=false; }
        return new State(remaining,run);
    }
    static void toggle(Context c,int id) { State s=state(c,id); SharedPreferences.Editor e=GlyphWidgetProvider.configs(c).edit(); if(s.running) e.putBoolean("timer_running."+id,false).putLong("timer_remaining."+id,s.remaining).apply(); else e.putBoolean("timer_running."+id,true).putLong("timer_end."+id,System.currentTimeMillis()+Math.max(1,s.remaining)*1000).apply(); }
    static void reset(Context c,int id) { GlyphWidgetProvider.configs(c).edit().putBoolean("timer_running."+id,false).putLong("timer_remaining."+id,300).apply(); }
    static void addMinute(Context c,int id) { State s=state(c,id); long n=s.remaining+60; SharedPreferences.Editor e=GlyphWidgetProvider.configs(c).edit(); if(s.running)e.putLong("timer_end."+id,System.currentTimeMillis()+n*1000); else e.putLong("timer_remaining."+id,n); e.apply(); }
    static final class State { final long remaining; final boolean running; State(long r,boolean b){remaining=r;running=b;} }
}
