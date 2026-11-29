package dev.glyphwidgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.appwidget.AppWidgetProvider;
import android.content.ComponentName;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.content.res.ColorStateList;
import android.graphics.Color;
import android.os.BatteryManager;
import android.os.Build;
import android.os.SystemClock;
import android.os.Bundle;
import android.view.View;
import android.widget.RemoteViews;
import android.util.TypedValue;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.Locale;

public class GlyphWidgetProvider extends AppWidgetProvider {
    static final String ACTION_WIDGET = "dev.glyphwidgets.ACTION_WIDGET";
    protected String kind() { return "clock"; }

    @Override public void onUpdate(Context context, AppWidgetManager manager, int[] ids) {
        for (int id : ids) update(context, manager, id, kind());
        if ("weather".equals(kind())) Weather.fetch(context);
        if ("steps".equals(kind())) Steps.read(context);
        if ("screen".equals(kind())) ScreenTime.read(context);
        if ("calendar".equals(kind())) CalendarData.refresh(context);
        if ("media".equals(kind())) MediaData.refresh(context);
    }

    @Override public void onDeleted(Context context, int[] ids) {
        SharedPreferences configs = context.getSharedPreferences("widget_configs", Context.MODE_PRIVATE);
        SharedPreferences.Editor editor = configs.edit();
        for (int id : ids) {
            String suffix = "." + id;
            for (String key : configs.getAll().keySet()) if (key.endsWith(suffix)) editor.remove(key);
            editor.remove("timer_running." + id).remove("timer_remaining." + id).remove("timer_end." + id);
            editor.remove("water_count." + id).remove("water_day." + id).remove("quote_index." + id);
        }
        editor.apply();
        super.onDeleted(context, ids);
    }

    @Override public void onAppWidgetOptionsChanged(Context context, AppWidgetManager manager, int appWidgetId, Bundle newOptions) {
        update(context,manager,appWidgetId,kind());
        super.onAppWidgetOptionsChanged(context,manager,appWidgetId,newOptions);
    }

    static SharedPreferences configs(Context c) { return c.getSharedPreferences("widget_configs", Context.MODE_PRIVATE); }
    static String configString(Context c, int id, String key, String fallback) {
        return configs(c).getString(key + "." + id, fallback);
    }
    static boolean configBoolean(Context c, int id, String key, boolean fallback) {
        return configs(c).getBoolean(key + "." + id, fallback);
    }

    @Override public void onReceive(Context context, Intent intent) {
        super.onReceive(context, intent);
        String action = intent.getAction();
        if (ACTION_WIDGET.equals(action)) {
            String widgetKind = intent.getStringExtra("kind");
            String command = intent.getStringExtra("command");
            int id = intent.getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, AppWidgetManager.INVALID_APPWIDGET_ID);
            if (!kind().equals(widgetKind) || command == null || !containsWidgetId(context,id)) return;
            performAction(context, widgetKind, command, id);
            if (id != AppWidgetManager.INVALID_APPWIDGET_ID) update(context, AppWidgetManager.getInstance(context), id, widgetKind);
            return;
        }
        if (Intent.ACTION_TIME_TICK.equals(action) || Intent.ACTION_TIME_CHANGED.equals(action) || Intent.ACTION_DATE_CHANGED.equals(action) || Intent.ACTION_TIMEZONE_CHANGED.equals(action) || Intent.ACTION_BATTERY_CHANGED.equals(action)) {
            AppWidgetManager manager = AppWidgetManager.getInstance(context);
            int[] ids = manager.getAppWidgetIds(new ComponentName(context, getClass()));
            for (int id : ids) update(context, manager, id, kind());
        }
    }

    private boolean containsWidgetId(Context context,int id) {
        if(id==AppWidgetManager.INVALID_APPWIDGET_ID)return false;
        int[] ids=AppWidgetManager.getInstance(context).getAppWidgetIds(new ComponentName(context,getClass()));
        for(int candidate:ids)if(candidate==id)return true;
        return false;
    }

    static void update(Context c, AppWidgetManager manager, int id, String kind) {
        RemoteViews v = new RemoteViews(c.getPackageName(), R.layout.widget);
        SharedPreferences p = c.getSharedPreferences("glyph", Context.MODE_PRIVATE);
        boolean h24 = configBoolean(c, id, "24h", p.getBoolean("24h", true));
        int accent = configs(c).getInt("accent_color."+id,p.getInt("accent_color",Color.rgb(215,25,33)));
        String label, value = "", detail = "";
        v.setViewVisibility(R.id.widget_clock, View.GONE);
        v.setViewVisibility(R.id.widget_clock_detail, View.GONE);
        v.setViewVisibility(R.id.widget_value, View.VISIBLE);
        v.setViewVisibility(R.id.widget_detail, View.VISIBLE);
        v.setViewVisibility(R.id.widget_graphic, View.GONE);
        v.setViewVisibility(R.id.widget_progress, View.GONE);
        v.setViewVisibility(R.id.widget_chronometer, View.GONE);
        v.setViewVisibility(R.id.widget_world, View.GONE);
        v.setViewVisibility(R.id.widget_actions, View.GONE);

        switch (kind) {
            case "metro":
                label = "ЧАСЫ / METRO";
                v.setViewVisibility(R.id.widget_clock, View.VISIBLE);
                v.setViewVisibility(R.id.widget_clock_detail, View.VISIBLE);
                v.setTextViewTextSize(R.id.widget_clock, TypedValue.COMPLEX_UNIT_SP, 47);
                v.setCharSequence(R.id.widget_clock, "setFormat24Hour", h24 ? "HH:mm" : "h:mm");
                v.setCharSequence(R.id.widget_clock, "setFormat12Hour", h24 ? "HH:mm" : "h:mm");
                v.setCharSequence(R.id.widget_clock_detail, "setFormat24Hour", "EEEE  /  dd MMM");
                v.setCharSequence(R.id.widget_clock_detail, "setFormat12Hour", "EEEE  /  dd MMM");
                v.setViewVisibility(R.id.widget_detail, View.GONE);
                break;
            case "orbit":
                label = "ЧАСЫ / ORBIT";
                value = new SimpleDateFormat(h24 ? "HH:mm" : "h:mm", Locale.getDefault()).format(new Date());
                detail = new SimpleDateFormat("EEEE  /  dd MMM", Locale.getDefault()).format(new Date()).toUpperCase(Locale.ROOT);
                v.setViewVisibility(R.id.widget_graphic, View.VISIBLE);
                v.setImageViewBitmap(R.id.widget_graphic, WidgetGraphics.orbit(c,accent));
                v.setTextViewTextSize(R.id.widget_value, TypedValue.COMPLEX_UNIT_SP, 17);
                break;
            case "weather":
                label = "ПОГОДА / NOW";
                String city = configString(c, id, "city", p.getString("city", "Moscow"));
                value = configString(c, id, "weather_temp", "--°");
                detail = configString(c, id, "weather_detail", city.toUpperCase(Locale.ROOT) + "  /  ОТКРОЙТЕ ДЛЯ НАСТРОЙКИ");
                v.setTextViewTextSize(R.id.widget_value, TypedValue.COMPLEX_UNIT_SP, 42);
                break;
            case "steps": {
                label = "ШАГИ / TODAY";
                if(!Steps.hasPermission(c)) { value="--"; detail="РАЗРЕШИТЕ ДОСТУП К ШАГАМ"; }
                else if(!Steps.hasSensor(c)) { value="--"; detail="ДАТЧИК ШАГОВ НЕ НАЙДЕН"; }
                else {
                    int steps = p.getInt("steps_today", 0);
                    value = String.format(Locale.getDefault(), "%,d", steps).replace(',', ' ');
                    detail = "ЦЕЛЬ  8 000  /  ШАГОВ ЗА ДЕНЬ";
                    int progress = Math.min(100, steps / 80);
                    v.setViewVisibility(R.id.widget_progress, View.VISIBLE);
                    v.setProgressBar(R.id.widget_progress, 100, progress, false);
                }
                break;
            }
            case "battery":
            case "battery_bars": {
                Intent b = c.registerReceiver(null, new IntentFilterCompat().batteryFilter());
                int level = b == null ? 0 : b.getIntExtra(BatteryManager.EXTRA_LEVEL, 0);
                int scale = b == null ? 100 : b.getIntExtra(BatteryManager.EXTRA_SCALE, 100);
                int pct = scale == 0 ? 0 : level * 100 / scale;
                boolean charging = b != null && (b.getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_CHARGING || b.getIntExtra(BatteryManager.EXTRA_STATUS, -1) == BatteryManager.BATTERY_STATUS_FULL);
                label = "ЗАРЯД / " + ("battery".equals(kind) ? "RING" : "BARS");
                value = pct + "%";
                detail = charging ? "ПИТАНИЕ ПОДКЛЮЧЕНО" : "АККУМУЛЯТОР";
                if ("battery".equals(kind)) {
                    v.setViewVisibility(R.id.widget_graphic, View.VISIBLE);
                    v.setImageViewBitmap(R.id.widget_graphic, WidgetGraphics.batteryRing(c, pct, accent));
                    v.setViewVisibility(R.id.widget_value, View.GONE);
                    v.setViewVisibility(R.id.widget_detail, View.GONE);
                } else {
                    v.setTextViewTextSize(R.id.widget_value, TypedValue.COMPLEX_UNIT_SP, 42);
                    v.setViewVisibility(R.id.widget_progress, View.VISIBLE);
                    v.setProgressBar(R.id.widget_progress, 100, pct, false);
                }
                break;
            }
            case "screen":
                label = "ЭКРАН / TODAY";
                value = ScreenTime.hasAccess(c)?p.getString("screen_time", "--ч --м"):"--ч --м";
                detail = ScreenTime.hasAccess(c)?"ВРЕМЯ ИСПОЛЬЗОВАНИЯ":"РАЗРЕШИТЕ ДОСТУП В ПРИЛОЖЕНИИ";
                v.setTextViewTextSize(R.id.widget_value, TypedValue.COMPLEX_UNIT_SP, 32);
                break;
            case "calendar":
                label="КАЛЕНДАРЬ / NEXT";
                value=p.getString("calendar_title","ОТКРОЙТЕ ПРИЛОЖЕНИЕ ДЛЯ НАСТРОЙКИ");
                detail=p.getString("calendar_detail","НУЖНО РАЗРЕШЕНИЕ К КАЛЕНДАРЮ");
                v.setTextViewTextSize(R.id.widget_value,TypedValue.COMPLEX_UNIT_SP,20);
                break;
            case "media":
                label="МУЗЫКА / NOW PLAYING";
                value=p.getString("media_title","ВКЛЮЧИТЕ ДОСТУП К МЕДИА");
                detail=p.getString("media_artist","НАЖМИТЕ ДЛЯ НАСТРОЙКИ ДОСТУПА");
                v.setTextViewTextSize(R.id.widget_value,TypedValue.COMPLEX_UNIT_SP,19);
                v.setViewVisibility(R.id.widget_actions,View.VISIBLE);
                v.setTextViewText(R.id.action_left,"|◀");
                v.setTextViewText(R.id.action_main,p.getBoolean("media_playing",false)?"Ⅱ  ПАУЗА":"▶  PLAY");
                v.setTextViewText(R.id.action_right,"▶|");
                v.setContentDescription(R.id.action_left,"Предыдущий трек");
                v.setContentDescription(R.id.action_main,p.getBoolean("media_playing",false)?"Пауза":"Воспроизвести");
                v.setContentDescription(R.id.action_right,"Следующий трек");
                setAction(c,v,R.id.action_left,kind,"media_previous",id);
                setAction(c,v,R.id.action_main,kind,"media_toggle",id);
                setAction(c,v,R.id.action_right,kind,"media_next",id);
                break;
            case "quick":
                label="БЫСТРЫЕ ДЕЙСТВИЯ";
                value="ОТКРЫТЬ СИСТЕМНЫЕ НАСТРОЙКИ";
                detail="WI-FI  /  BLUETOOTH  /  ЭКРАН";
                v.setTextViewTextSize(R.id.widget_value,TypedValue.COMPLEX_UNIT_SP,14);
                v.setViewVisibility(R.id.widget_actions,View.VISIBLE);
                v.setTextViewText(R.id.action_left,"WI-FI");
                v.setTextViewText(R.id.action_main,"BLUETOOTH");
                v.setTextViewText(R.id.action_right,"ЭКРАН");
                v.setContentDescription(R.id.action_left,"Открыть настройки Wi-Fi");
                v.setContentDescription(R.id.action_main,"Открыть настройки Bluetooth");
                v.setContentDescription(R.id.action_right,"Открыть настройки экрана");
                setSettingsAction(c,v,R.id.action_left,android.provider.Settings.ACTION_WIFI_SETTINGS,id);
                setSettingsAction(c,v,R.id.action_main,android.provider.Settings.ACTION_BLUETOOTH_SETTINGS,id);
                setSettingsAction(c,v,R.id.action_right,android.provider.Settings.ACTION_DISPLAY_SETTINGS,id);
                break;
            case "timer": {
                label = "GLYPH TIMER";
                TimerWidget.State timer = TimerWidget.state(c, id);
                v.setViewVisibility(R.id.widget_chronometer, View.VISIBLE);
                v.setViewVisibility(R.id.widget_value, View.GONE);
                v.setChronometerCountDown(R.id.widget_chronometer, true);
                long base = SystemClock.elapsedRealtime() + timer.remaining * 1000L;
                v.setChronometer(R.id.widget_chronometer, base, "%s", timer.running && timer.remaining > 0);
                detail = timer.running ? "ИДЁТ  /  НАЖМИТЕ ПАУЗА" : "5 МИНУТ  /  ЗАПУСК ПО КНОПКЕ";
                v.setViewVisibility(R.id.widget_actions, View.VISIBLE);
                v.setTextViewText(R.id.action_left, "↺");
                v.setTextViewText(R.id.action_main, timer.running ? "Ⅱ  ПАУЗА" : "▶  СТАРТ");
                v.setTextViewText(R.id.action_right, "+1м");
                setAction(c, v, R.id.action_left, kind, "timer_reset", id);
                setAction(c, v, R.id.action_main, kind, "timer_toggle", id);
                setAction(c, v, R.id.action_right, kind, "timer_add", id);
                break;
            }
            case "water": {
                label = "ВОДА / DAILY";
                int count = waterCount(c, id);
                value = String.valueOf(count);
                detail = "СТАКАНОВ СЕГОДНЯ";
                v.setViewVisibility(R.id.widget_actions, View.VISIBLE);
                v.setTextViewText(R.id.action_left, "−");
                v.setTextViewText(R.id.action_main, "＋  ДОБАВИТЬ СТАКАН");
                v.setTextViewText(R.id.action_right, "↺");
                setAction(c, v, R.id.action_left, kind, "water_minus", id);
                setAction(c, v, R.id.action_main, kind, "water_plus", id);
                setAction(c, v, R.id.action_right, kind, "water_reset", id);
                break;
            }
            case "quote": {
                String[] quotes = {"Меньше шума,\nбольше смысла.", "Тишина — тоже\nсигнал.", "Каждая точка\nважна.", "Делай нужное.\nОстальное убери."};
                int index = Math.floorMod(configs(c).getInt("quote_index." + id, 0), quotes.length);
                label = "ЦИТАТА / " + String.format(Locale.ROOT, "%02d", index + 1);
                value = quotes[index]; detail = "НАЖМИТЕ ДЛЯ СЛЕДУЮЩЕЙ";
                v.setTextViewTextSize(R.id.widget_value, TypedValue.COMPLEX_UNIT_SP, 21);
                break;
            }
            case "note":
                label = "ЗАМЕТКА / STICKY";
                value = configString(c, id, "note", p.getString("note", "Нажмите, чтобы\nоставить заметку"));
                detail = "НАЖМИТЕ, ЧТОБЫ ИЗМЕНИТЬ";
                v.setTextViewTextSize(R.id.widget_value, TypedValue.COMPLEX_UNIT_SP, 18);
                break;
            case "world":
                label = "МИРОВЫЕ ЧАСЫ";
                detail = "МОСКВА  /  ЛОНДОН  /  ТОКИО";
                v.setViewVisibility(R.id.widget_value, View.GONE);
                v.setViewVisibility(R.id.widget_detail, View.GONE);
                v.setViewVisibility(R.id.widget_world, View.VISIBLE);
                v.setCharSequence(R.id.world_moscow, "setTimeZone", "Europe/Moscow");
                v.setCharSequence(R.id.world_london, "setTimeZone", "Europe/London");
                v.setCharSequence(R.id.world_tokyo, "setTimeZone", "Asia/Tokyo");
                for (int clockId : new int[]{R.id.world_moscow, R.id.world_london, R.id.world_tokyo}) {
                    v.setCharSequence(clockId, "setFormat24Hour", h24 ? "HH:mm" : "h:mm");
                    v.setCharSequence(clockId, "setFormat12Hour", h24 ? "HH:mm" : "h:mm");
                }
                break;
            case "life": {
                label = "LIFE IN DOTS";
                java.util.Calendar now = java.util.Calendar.getInstance();
                int hour = now.get(java.util.Calendar.HOUR_OF_DAY);
                int minute = now.get(java.util.Calendar.MINUTE);
                int dayProgress = (hour * 60 + minute) * 100 / 1440;
                value = dayProgress + "%";
                detail = "СЕГОДНЯ  /  ВРЕМЯ ПРОХОДИТ";
                v.setViewVisibility(R.id.widget_graphic, View.VISIBLE);
                v.setImageViewBitmap(R.id.widget_graphic, WidgetGraphics.lifeDots(c, dayProgress, accent));
                v.setTextViewTextSize(R.id.widget_value, TypedValue.COMPLEX_UNIT_SP, 28);
                break;
            }
            default:
                label = "ЧАСЫ / DIGITAL";
                v.setViewVisibility(R.id.widget_clock, View.VISIBLE);
                v.setViewVisibility(R.id.widget_clock_detail, View.VISIBLE);
                v.setCharSequence(R.id.widget_clock, "setFormat24Hour", p.getBoolean("24h", true) ? "HH:mm" : "h:mm");
                v.setCharSequence(R.id.widget_clock, "setFormat12Hour", p.getBoolean("24h", true) ? "HH:mm" : "h:mm");
                v.setCharSequence(R.id.widget_clock_detail, "setFormat24Hour", "EEEE  /  dd MMM");
                v.setCharSequence(R.id.widget_clock_detail, "setFormat12Hour", "EEEE  /  dd MMM");
                v.setViewVisibility(R.id.widget_detail, View.GONE);
                break;
        }
        Bundle options=manager.getAppWidgetOptions(id);
        int minWidth=options==null?220:options.getInt(AppWidgetManager.OPTION_APPWIDGET_MIN_WIDTH,220);
        if(minWidth<180) {
            float density=c.getResources().getDisplayMetrics().density;
            int horizontal=(int)(8*density+0.5f),vertical=(int)(10*density+0.5f);
            v.setViewPadding(R.id.widget_root,horizontal,vertical,horizontal,vertical);
            v.setViewVisibility(R.id.widget_clock_detail,View.GONE);
            if(!"battery".equals(kind)) v.setViewVisibility(R.id.widget_detail,View.GONE);
            if("metro".equals(kind)) v.setTextViewTextSize(R.id.widget_clock,TypedValue.COMPLEX_UNIT_SP,30);
            else if("clock".equals(kind)) v.setTextViewTextSize(R.id.widget_clock,TypedValue.COMPLEX_UNIT_SP,30);
            if("screen".equals(kind)||"note".equals(kind)||"quote".equals(kind)) v.setTextViewTextSize(R.id.widget_value,TypedValue.COMPLEX_UNIT_SP,20);
        }
        v.setTextViewText(R.id.widget_label, label);
        v.setTextViewText(R.id.widget_value, value);
        v.setTextViewText(R.id.widget_detail, detail);
        v.setTextViewText(R.id.widget_index, kindIndex(kind));
        v.setTextColor(R.id.widget_index,accent);
        if(Build.VERSION.SDK_INT>=31) {
            ColorStateList tint=ColorStateList.valueOf(accent);
            v.setColorStateList(R.id.widget_mark,"setBackgroundTintList",tint);
            if("timer".equals(kind)||"water".equals(kind))v.setColorStateList(R.id.action_main,"setBackgroundTintList",tint);
            if("steps".equals(kind)||"battery_bars".equals(kind))v.setColorStateList(R.id.widget_progress,"setProgressTintList",tint);
        }

        Intent open = new Intent(c, MainActivity.class).putExtra("widget_kind", kind).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, id).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        if ("quote".equals(kind)) {
            v.setOnClickPendingIntent(R.id.widget_root, actionIntent(c, kind, "quote_next", id));
        } else {
            v.setOnClickPendingIntent(R.id.widget_root, PendingIntent.getActivity(c, id + kind.hashCode(), open, PendingIntent.FLAG_UPDATE_CURRENT | immutableFlag()));
        }
        manager.updateAppWidget(id, v);
    }

    static void refreshAll(Context c) {
        AppWidgetManager m = AppWidgetManager.getInstance(c);
        refreshType(c, m, ClockWidget.class, "clock");
        refreshType(c, m, MetroClockWidget.class, "metro");
        refreshType(c, m, OrbitClockWidget.class, "orbit");
        refreshType(c, m, BatteryWidget.class, "battery");
        refreshType(c, m, BatteryBarsWidget.class, "battery_bars");
        refreshType(c, m, StepsWidget.class, "steps");
        refreshType(c, m, WeatherWidget.class, "weather");
        refreshType(c, m, ScreenWidget.class, "screen");
        refreshType(c, m, TimerWidget.class, "timer");
        refreshType(c, m, WaterWidget.class, "water");
        refreshType(c, m, QuoteWidget.class, "quote");
        refreshType(c, m, NoteWidget.class, "note");
        refreshType(c, m, WorldClockWidget.class, "world");
        refreshType(c, m, LifeWidget.class, "life");
        refreshType(c,m,CalendarWidget.class,"calendar");
        refreshType(c,m,MediaWidget.class,"media");
        refreshType(c,m,QuickActionsWidget.class,"quick");
    }
    static void refreshData(Context c) { Weather.fetch(c); Steps.read(c); ScreenTime.read(c); CalendarData.refresh(c); MediaData.refresh(c); refreshAll(c); }
    static void refreshScreen(Context c) { AppWidgetManager m=AppWidgetManager.getInstance(c); for(int id:m.getAppWidgetIds(new ComponentName(c,ScreenWidget.class))) update(c,m,id,"screen"); }
    private static void refreshType(Context c, AppWidgetManager m, Class<?> cls, String kind) {
        for (int id : m.getAppWidgetIds(new ComponentName(c, cls))) update(c, m, id, kind);
    }
    private static int immutableFlag() { return Build.VERSION.SDK_INT >= 23 ? PendingIntent.FLAG_IMMUTABLE : 0; }
    private static String kindIndex(String kind) {
        String[] kinds = {"clock", "metro", "orbit", "weather", "steps", "battery", "battery_bars", "screen", "timer", "water", "quote", "note", "world", "life", "calendar", "media", "quick"};
        for (int i=0;i<kinds.length;i++) if (kinds[i].equals(kind)) return String.format(Locale.ROOT, "%02d", i+1);
        return "00";
    }
    private static void setAction(Context c, RemoteViews v, int viewId, String kind, String command, int widgetId) {
        v.setOnClickPendingIntent(viewId, actionIntent(c, kind, command, widgetId));
    }
    private static PendingIntent actionIntent(Context c, String kind, String command, int widgetId) {
        Intent i = new Intent(c, provider(kind)).setAction(ACTION_WIDGET).putExtra("kind", kind).putExtra("command", command).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID, widgetId);
        return PendingIntent.getBroadcast(c, widgetId * 31 + command.hashCode(), i, PendingIntent.FLAG_UPDATE_CURRENT | immutableFlag());
    }
    private static void setSettingsAction(Context c,RemoteViews v,int viewId,String action,int widgetId) {
        Intent intent=new Intent(action).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        PendingIntent pending=PendingIntent.getActivity(c,widgetId*31+action.hashCode(),intent,PendingIntent.FLAG_UPDATE_CURRENT|immutableFlag());
        v.setOnClickPendingIntent(viewId,pending);
    }
    private static Class<?> provider(String kind) {
        if ("metro".equals(kind)) return MetroClockWidget.class;
        if ("orbit".equals(kind)) return OrbitClockWidget.class;
        if ("battery".equals(kind)) return BatteryWidget.class;
        if ("battery_bars".equals(kind)) return BatteryBarsWidget.class;
        if ("steps".equals(kind)) return StepsWidget.class;
        if ("weather".equals(kind)) return WeatherWidget.class;
        if ("screen".equals(kind)) return ScreenWidget.class;
        if ("timer".equals(kind)) return TimerWidget.class;
        if ("water".equals(kind)) return WaterWidget.class;
        if ("quote".equals(kind)) return QuoteWidget.class;
        if ("note".equals(kind)) return NoteWidget.class;
        if ("world".equals(kind)) return WorldClockWidget.class;
        if ("life".equals(kind)) return LifeWidget.class;
        if ("calendar".equals(kind)) return CalendarWidget.class;
        if ("media".equals(kind)) return MediaWidget.class;
        if ("quick".equals(kind)) return QuickActionsWidget.class;
        return ClockWidget.class;
    }
    private static void performAction(Context c, String kind, String command, int id) {
        if (kind == null || command == null) return;
        if ("quote_next".equals(command)) { SharedPreferences configs=configs(c); configs.edit().putInt("quote_index."+id,configs.getInt("quote_index."+id,0)+1).apply(); }
        if ("water_plus".equals(command)) configs(c).edit().putInt("water_count."+id, waterCount(c,id)+1).apply();
        if ("water_minus".equals(command)) configs(c).edit().putInt("water_count."+id, Math.max(0, waterCount(c,id)-1)).apply();
        if ("water_reset".equals(command)) configs(c).edit().putInt("water_count."+id, 0).apply();
        if ("timer_toggle".equals(command)) TimerWidget.toggle(c,id);
        if ("timer_reset".equals(command)) TimerWidget.reset(c,id);
        if ("timer_add".equals(command)) TimerWidget.addMinute(c,id);
        if(command.startsWith("media_"))MediaData.control(c,command);
    }
    private static int waterCount(Context c, int id) {
        SharedPreferences p=configs(c);
        String today = new SimpleDateFormat("yyyyMMdd", Locale.US).format(new Date());
        if (!today.equals(p.getString("water_day."+id, ""))) {
            p.edit().putString("water_day."+id, today).putInt("water_count."+id, 0).apply();
            return 0;
        }
        return p.getInt("water_count."+id, 0);
    }
}

class IntentFilterCompat { android.content.IntentFilter batteryFilter() { return new android.content.IntentFilter(Intent.ACTION_BATTERY_CHANGED); } }
