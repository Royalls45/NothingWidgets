package dev.glyphwidgets;

import android.app.*;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.os.Build;
import android.os.SystemClock;

public class TimerWidget extends GlyphWidgetProvider {
    @Override protected String kind(){return "timer";}
    static final class State {
        final long remaining;
        final boolean running;
        State(long seconds,boolean active){remaining=seconds;running=active;}
    }
    static long duration(Context c,int id){return configs(c).getInt("goal."+id,5)*60L;}
    static State state(Context c,int id){
        SharedPreferences p=configs(c);
        boolean active=p.getBoolean("timer_running."+id,false);
        long seconds=active?Math.max(0,(p.getLong("timer_end."+id,0)-System.currentTimeMillis()+999)/1000)
                :p.getLong("timer_remaining."+id,duration(c,id));
        return new State(seconds,active && seconds>0);
    }
    private static PendingIntent alarm(Context c,int id){
        Intent i=new Intent(c,TimerWidget.class).setAction("dev.glyphwidgets.FINISH").putExtra("id",id);
        return PendingIntent.getBroadcast(c,id,i,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
    }
    static void cancel(Context c,int id){
        c.getSystemService(AlarmManager.class).cancel(alarm(c,id));
        c.getSystemService(NotificationManager.class).cancel(id);
    }
    private static void schedule(Context c,int id,long end){
        AlarmManager manager=c.getSystemService(AlarmManager.class);
        PendingIntent target=alarm(c,id);
        try {
            if(Build.VERSION.SDK_INT<31 || manager.canScheduleExactAlarms()){
                manager.setExactAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,end,target);
                return;
            }
        } catch(SecurityException ignored){}
        manager.setAndAllowWhileIdle(AlarmManager.RTC_WAKEUP,end,target);
    }
    private static void save(Context c,int id,long seconds,boolean active){
        cancel(c,id);
        long end=System.currentTimeMillis()+seconds*1000;
        configs(c).edit().putBoolean("timer_running."+id,active).putLong("timer_remaining."+id,seconds)
            .putLong("timer_end."+id,end).apply();
        if(active)schedule(c,id,end);
    }
    static void toggle(Context c,int id){
        State s=state(c,id);
        save(c,id,s.remaining==0?duration(c,id):s.remaining,!s.running);
    }
    static void reset(Context c,int id){save(c,id,duration(c,id),false);}
    static void addMinute(Context c,int id){State s=state(c,id);save(c,id,s.remaining+60,s.running);}
    @Override public void onReceive(Context c,Intent intent){
        String action=intent.getAction();
        if(Intent.ACTION_BOOT_COMPLETED.equals(action)||AlarmManager.ACTION_SCHEDULE_EXACT_ALARM_PERMISSION_STATE_CHANGED.equals(action)){
            for(int id:AppWidgetManager.getInstance(c).getAppWidgetIds(new ComponentName(c,TimerWidget.class))){
                if(configs(c).getBoolean("timer_running."+id,false))schedule(c,id,configs(c).getLong("timer_end."+id,0));
                update(c,AppWidgetManager.getInstance(c),id,"timer");
            }
        } else if("dev.glyphwidgets.FINISH".equals(action)){
            int id=intent.getIntExtra("id",-1);
            if(!configs(c).getBoolean("timer_running."+id,false)||state(c,id).running)return;
            save(c,id,0,false);
            update(c,AppWidgetManager.getInstance(c),id,"timer");
            NotificationManager nm=c.getSystemService(NotificationManager.class);
            NotificationChannel channel=new NotificationChannel("timer","Таймеры",NotificationManager.IMPORTANCE_HIGH);
            channel.enableVibration(true);
            nm.createNotificationChannel(channel);
            if(nm.areNotificationsEnabled()){
                Intent open=new Intent(c,MainActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id);
                nm.notify(id,new Notification.Builder(c,"timer").setSmallIcon(android.R.drawable.ic_lock_idle_alarm)
                    .setContentTitle("Время вышло").setContentText("Таймер завершён").setCategory(Notification.CATEGORY_ALARM)
                    .setContentIntent(PendingIntent.getActivity(c,id,open,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT))
                    .setAutoCancel(true).build());
            }
        } else super.onReceive(c,intent);
    }
}
