package dev.glyphwidgets;

import android.Manifest;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract.Calendars;
import android.provider.CalendarContract.Instances;
import android.text.format.DateFormat;
import android.widget.Button;
import java.text.SimpleDateFormat;
import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;

final class CalendarData {
    private static final ExecutorService EXECUTOR=Executors.newSingleThreadExecutor();
    static void choose(MainActivity activity,Button button,long[] selected){
        EXECUTOR.execute(()->{
            ArrayList<String> names=new ArrayList<>();
            ArrayList<Long> ids=new ArrayList<>();
            names.add("Все видимые календари");
            ids.add(-1L);
            try(Cursor rows=activity.getContentResolver().query(Calendars.CONTENT_URI,
                    new String[]{Calendars._ID,Calendars.CALENDAR_DISPLAY_NAME},Calendars.VISIBLE+"=1",null,Calendars.CALENDAR_DISPLAY_NAME)){
                if(rows!=null)while(rows.moveToNext()){
                    ids.add(rows.getLong(0));
                    names.add(rows.getString(1));
                }
            }catch(RuntimeException unavailable){
                activity.runOnUiThread(()->button.setText("Повторить выбор календаря"));
                return;
            }
            activity.runOnUiThread(()->{
                if(activity.isFinishing()||activity.isDestroyed())return;
                new android.app.AlertDialog.Builder(activity).setTitle("Календарь")
                    .setSingleChoiceItems(names.toArray(new String[0]),ids.indexOf(selected[0]),(dialog,index)->{
                        selected[0]=ids.get(index);
                        button.setText(names.get(index));
                        dialog.dismiss();
                    }).show();
            });
        });
    }
    static void refresh(Context context){
        Context app=context.getApplicationContext();
        EXECUTOR.execute(()->{
            AppWidgetManager manager=AppWidgetManager.getInstance(app);
            SharedPreferences p=GlyphWidgetProvider.configs(app);
            for(int id:manager.getAppWidgetIds(new ComponentName(app,CalendarWidget.class))){
                long source=p.getLong("source."+id,-1);
                String title="Нет событий", detail="Следующие 60 дней";
                long now=System.currentTimeMillis();
                Uri.Builder uri=Instances.CONTENT_URI.buildUpon();
                ContentUris.appendId(uri,now);
                ContentUris.appendId(uri,now+60L*86400000);
                String filter=Instances.VISIBLE+"=1 AND "+Instances.END+">? AND "+"("+Instances.STATUS+" IS NULL OR "+Instances.STATUS+"!="+Instances.STATUS_CANCELED+")";
                String[] args={String.valueOf(now)};
                if(source!=-1){
                    filter+=" AND "+Instances.CALENDAR_ID+"=?";
                    args=new String[]{String.valueOf(now),String.valueOf(source)};
                }
                if(app.checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED){
                    try(Cursor rows=app.getContentResolver().query(uri.build(),new String[]{Instances.TITLE,Instances.BEGIN,Instances.ALL_DAY},filter,args,Instances.BEGIN+" ASC")){
                        if(rows!=null&&rows.moveToFirst()){
                            title=rows.getString(0);
                            if(title==null||title.trim().isEmpty())title="Событие";
                            Date date=new Date(rows.getLong(1));
                            boolean all=rows.getInt(2)!=0;
                            SimpleDateFormat day=new SimpleDateFormat("EEE, d MMM",Locale.getDefault());
                            if(all)day.setTimeZone(TimeZone.getTimeZone("UTC"));
                            detail=day.format(date)+" · "+(all?"Весь день":DateFormat.getTimeFormat(app).format(date));
                        }
                    }catch(RuntimeException error){title="Календарь недоступен";detail="Проверьте доступ";}
                } else {title="Открыть доступ";detail="";}
                if(source!=p.getLong("source."+id,-1)||manager.getAppWidgetInfo(id)==null)continue;
                p.edit().putString("calendar_title."+id,title).putString("calendar_detail."+id,detail).apply();
                GlyphWidgetProvider.update(app,manager,id,"calendar");
            }
        });
    }
}
