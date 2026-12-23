package dev.glyphwidgets;

import android.Manifest;
import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.pm.PackageManager;
import android.database.Cursor;
import android.net.Uri;
import android.provider.CalendarContract;
import android.text.format.DateFormat;

import java.util.Date;
import java.util.Calendar;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class CalendarData {
    private static final ExecutorService EXECUTOR=Executors.newSingleThreadExecutor();
    private CalendarData() {}

    static void refresh(Context context) {
        Context app=context.getApplicationContext();
        EXECUTOR.execute(() -> {
            if(app.checkSelfPermission(Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED) {
                app.getSharedPreferences("glyph",Context.MODE_PRIVATE).edit()
                    .putString("calendar_title","ДОСТУП НЕ РАЗРЕШЁН")
                    .putString("calendar_detail","РАЗРЕШИТЕ ДОСТУП В ПРИЛОЖЕНИИ").apply();
                updateWidgets(app);
                return;
            }
            long now=System.currentTimeMillis();
            Uri.Builder builder=CalendarContract.Instances.CONTENT_URI.buildUpon();
            android.content.ContentUris.appendId(builder,now);
            android.content.ContentUris.appendId(builder,now+60L*24*60*60*1000);
            String[] projection={CalendarContract.Instances.TITLE,CalendarContract.Instances.BEGIN,CalendarContract.Instances.ALL_DAY};
            try(Cursor cursor=app.getContentResolver().query(builder.build(),projection,null,null,CalendarContract.Instances.BEGIN+" ASC")) {
                String title="НЕТ БЛИЖАЙШИХ СОБЫТИЙ", detail="СЛЕДУЮЩИЕ 60 ДНЕЙ";
                if(cursor!=null&&cursor.moveToFirst()) {
                    String event=cursor.getString(0);
                    long begin=cursor.getLong(1);
                    boolean allDay=cursor.getInt(2)!=0;
                    Calendar eventDay=Calendar.getInstance();eventDay.setTimeInMillis(begin);
                    Calendar today=Calendar.getInstance();
                    boolean sameDay=eventDay.get(Calendar.YEAR)==today.get(Calendar.YEAR)&&eventDay.get(Calendar.DAY_OF_YEAR)==today.get(Calendar.DAY_OF_YEAR);
                    String when=allDay?DateFormat.getDateFormat(app).format(new Date(begin)):DateFormat.getTimeFormat(app).format(new Date(begin));
                    title=event==null||event.trim().isEmpty()?"СОБЫТИЕ":event.trim();
                    detail=allDay?"ВЕСЬ ДЕНЬ  /  "+when:(sameDay?"СЕГОДНЯ":DateFormat.getDateFormat(app).format(new Date(begin)))+"  /  "+when;
                }
                app.getSharedPreferences("glyph",Context.MODE_PRIVATE).edit().putString("calendar_title",title).putString("calendar_detail",detail).apply();
                updateWidgets(app);
            } catch(SecurityException ignored) {
                app.getSharedPreferences("glyph",Context.MODE_PRIVATE).edit().putString("calendar_title","ДОСТУП НЕ РАЗРЕШЁН").putString("calendar_detail","РАЗРЕШИТЕ ДОСТУП В ПРИЛОЖЕНИИ").apply();
                updateWidgets(app);
            } catch(Exception ignored) {
                // Keep the last successful event snapshot if the calendar provider is unavailable.
            }
        });
    }

    private static void updateWidgets(Context context) {
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        for(int id:manager.getAppWidgetIds(new ComponentName(context,CalendarWidget.class)))
            GlyphWidgetProvider.update(context,manager,id,"calendar");
    }
}
