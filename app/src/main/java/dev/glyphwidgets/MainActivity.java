package dev.glyphwidgets;

import android.Manifest;
import android.app.Activity;
import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.graphics.Typeface;
import android.os.Build;
import android.os.Bundle;
import android.provider.Settings;
import android.widget.Button;
import android.app.AlertDialog;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;
import android.content.SharedPreferences;
import android.widget.RadioButton;
import android.widget.RadioGroup;

public class MainActivity extends Activity {
    private static final int DEFAULT_ACCENT=Color.rgb(215,25,33);
    private static final int[] ACCENTS={Color.rgb(215,25,33),Color.rgb(242,242,240),Color.rgb(72,164,255)};
    private int editingWidgetId = AppWidgetManager.INVALID_APPWIDGET_ID;
    private String editingWidgetKind;
    private boolean widgetSetupMode;
    private EditText city;
    private EditText note;
    private TextView status;
    private int pad(float dp) { return (int)(dp * getResources().getDisplayMetrics().density + .5f); }
    @Override public void onCreate(Bundle b) {
        super.onCreate(b);
        editingWidgetId=getIntent().getIntExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,AppWidgetManager.INVALID_APPWIDGET_ID);
        widgetSetupMode=AppWidgetManager.ACTION_APPWIDGET_CONFIGURE.equals(getIntent().getAction());
        if(editingWidgetId!=AppWidgetManager.INVALID_APPWIDGET_ID) {
            android.appwidget.AppWidgetProviderInfo info=AppWidgetManager.getInstance(this).getAppWidgetInfo(editingWidgetId);
            if(info==null||!getPackageName().equals(info.provider.getPackageName())) {
                editingWidgetId=AppWidgetManager.INVALID_APPWIDGET_ID;
                widgetSetupMode=false;
            } else {
                editingWidgetKind=kindForProvider(info.provider.getClassName());
            }
        }
        getWindow().setStatusBarColor(Color.rgb(8,8,8));
        getWindow().setNavigationBarColor(Color.rgb(8,8,8));
        build();
    }
    private TextView text(String s, int size, int color, boolean mono) {
        TextView t=new TextView(this); t.setText(s); t.setTextSize(size); t.setTextColor(color); t.setFontFeatureSettings(mono ? "kern" : ""); if(mono)t.setTypeface(Typeface.MONOSPACE); return t;
    }
    private void build() {
        int white=Color.WHITE, grey=Color.rgb(160,160,160), red=Color.rgb(230,35,43);
        LinearLayout page=new LinearLayout(this); page.setOrientation(LinearLayout.VERTICAL); page.setPadding(pad(22),pad(28),pad(22),pad(26)); page.setBackgroundColor(Color.rgb(8,8,8));
        ScrollView scroll=new ScrollView(this); scroll.setFitsSystemWindows(true); scroll.setFillViewport(true); scroll.addView(page);
        page.addView(text("GLYPH\nWIDGETS",34,white,true)); TextView intro=text("Минималистичные виджеты для любого Android",14,grey,false); intro.setPadding(0,pad(10),0,pad(24)); page.addView(intro);
        if(editingWidgetId!=AppWidgetManager.INVALID_APPWIDGET_ID) {
            buildInstanceEditor(page);
            setContentView(scroll);
            return;
        }
        android.widget.HorizontalScrollView tabs=new android.widget.HorizontalScrollView(this);
        LinearLayout row=new LinearLayout(this);
        tabs.addView(row);
        page.addView(tabs,lp(-1,52,0,10));
        String[] groups={"Все","Часы","День","Система","Настройки"};
        for(int i=0;i<groups.length;i++){
            int index=i;
            Button filter=button(groups[i]);
            row.addView(filter);
            filter.setOnClickListener(v->{
                for(int n=0;n<page.getChildCount();n++){
                    android.view.View item=page.getChildAt(n);
                    if(item.getTag() instanceof Integer)item.setVisibility(index==0||item.getTag().equals(index)?0:8);
                    else if(n>page.indexOfChild(tabs))item.setVisibility(index==0||index==4?0:8);
                }
                scroll.scrollTo(0,0);
            });
        }
        addCard(page,"01 / DIGITAL CLOCK","Точечные часы с датой", "clock"); addCard(page,"02 / METRO CLOCK","Крупные часы с датой", "metro"); addCard(page,"03 / ORBIT CLOCK","Орбитальный циферблат", "orbit");
        addCard(page,"04 / WEATHER","Текущая температура • Open-Meteo", "weather"); addCard(page,"05 / PEDOMETER","Шаги за день • датчик телефона", "steps"); addCard(page,"06 / BATTERY RING","Кольцо уровня заряда", "battery"); addCard(page,"07 / BATTERY BARS","Заряд полосой", "battery_bars"); addCard(page,"08 / SCREEN TIME","Общее время использования за день", "screen");
        addCard(page,"09 / TIMER","Запуск, пауза, сброс и +1 минута", "timer"); addCard(page,"10 / WATER","Счётчик стаканов на сегодня", "water"); addCard(page,"11 / QUOTE","Цитаты по нажатию", "quote"); addCard(page,"12 / STICKY NOTE","Сохранённая заметка", "note"); addCard(page,"13 / WORLD CLOCK","Три города на выбор из списка", "world"); addCard(page,"14 / LIFE IN DOTS","Прогресс текущего дня", "life"); addCard(page,"15 / CALENDAR","Ближайшее событие из календаря", "calendar"); addCard(page,"16 / MEDIA","Активный плеер и кнопки управления", "media"); addCard(page,"17 / QUICK ACTIONS","Переход в Wi-Fi, Bluetooth и настройки экрана", "quick");
        addCard(page,"18 / STOPWATCH","Секундомер с отсечкой круга", "stopwatch");
        addCard(page,"19 / COUNTER","Свой счётчик с названием и сбросом", "counter");
        addCard(page,"20 / VOLUME","Громкость музыки и отключение звука", "volume");
        addCard(page,"21 / FOLDER","Четыре приложения с запуском в одно касание", "folder");
        TextView lockInfo = text("ЭКРАН БЛОКИРОВКИ",11,red,true); page.addView(lockInfo,lp(-1,-2,18,4));
        TextView lockStatus = text("Поддержка виджетов на экране блокировки зависит от версии Android и прошивки. Добавление доступно только через системный хост.",13,grey,false); page.addView(lockStatus,lp(-1,-2,0,10));
        SharedPreferences defaults=getSharedPreferences("glyph",0);
        city=new EditText(this); city.setSingleLine(true); city.setTextColor(white); city.setHintTextColor(grey); city.setHint("Город, например Moscow"); city.setText(defaults.getString("city","Moscow")); city.setPadding(pad(12),0,pad(12),0); city.setBackgroundColor(Color.rgb(25,25,25)); page.addView(city,lp(-1,54,0,12));
        note=new EditText(this); note.setMinLines(2); note.setMaxLines(4); note.setTextColor(white); note.setHintTextColor(grey); note.setHint("Текст заметки для виджета"); note.setText(defaults.getString("note","")); note.setPadding(pad(12),pad(8),pad(12),pad(8)); note.setBackgroundColor(Color.rgb(25,25,25)); page.addView(note,lp(-1,-2,0,12));
        Switch format=new Switch(this); format.setText("24-часовой формат"); format.setTextColor(white); format.setChecked(defaults.getBoolean("24h",true)); page.addView(format,lp(-1,48,0,8));
        RadioGroup accent=accentPicker(defaults.getInt("accent_color",DEFAULT_ACCENT)); page.addView(text("ЦВЕТ АКЦЕНТА ДЛЯ НОВЫХ ВИДЖЕТОВ",10,grey,true),lp(-1,-2,8,0)); page.addView(accent,lp(-1,48,0,8));
        Button save=button("СОХРАНИТЬ НАСТРОЙКИ"); page.addView(save,lp(-1,52,0,8));
        save.setOnClickListener(v->{defaults.edit().putString("city",city.getText().toString().trim().isEmpty()?"Moscow":city.getText().toString().trim()).putString("note",note.getText().toString().trim().isEmpty()?"Нажмите, чтобы оставить заметку":note.getText().toString().trim()).putBoolean("24h",format.isChecked()).putInt("accent_color",selectedAccent(accent)).apply(); GlyphWidgetProvider.refreshData(this); status.setText("ГОТОВО  /  ВИДЖЕТЫ ОБНОВЛЯЮТСЯ");});
        Button steps=button("РАЗРЕШИТЬ ДОСТУП К ШАГАМ"); page.addView(steps,lp(-1,50,0,8)); steps.setOnClickListener(v->{if(Build.VERSION.SDK_INT>=29 && checkSelfPermission(Manifest.permission.ACTIVITY_RECOGNITION)!=PackageManager.PERMISSION_GRANTED) requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},41); else {Steps.read(this); status.setText("ДАТЧИК ШАГОВ ВКЛЮЧЁН");}});
        Button usage=button("РАЗРЕШИТЬ СТАТИСТИКУ ЭКРАНА"); page.addView(usage,lp(-1,50,0,8)); usage.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        Button calendarAccess=button("РАЗРЕШИТЬ ДОСТУП К КАЛЕНДАРЮ"); page.addView(calendarAccess,lp(-1,50,0,8)); calendarAccess.setOnClickListener(v->{if(checkSelfPermission(Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED)requestPermissions(new String[]{Manifest.permission.READ_CALENDAR},42);else{CalendarData.refresh(this);status.setText("КАЛЕНДАРЬ ОБНОВЛЁН");}});
        if(BuildConfig.DEBUG){Button mediaAccess=button("НАСТРОИТЬ ДОСТУП К МЕДИА"); page.addView(mediaAccess,lp(-1,50,0,8)); mediaAccess.setOnClickListener(v->openMediaAccessSettings());}
        page.addView(text("Android запрашивает доступ к уведомлениям. Приложение использует его для чтения активной медиасессии и команд воспроизведения.",11,grey,false),lp(-1,-2,0,8));
        status=text("НАЖМИТЕ ВИДЖЕТ, ЧТОБЫ ОБНОВИТЬ ДАННЫЕ",10,grey,true); status.setPadding(0,pad(18),0,0); page.addView(status);
        setContentView(scroll); GlyphWidgetProvider.refreshData(this);
    }
    private void buildInstanceEditor(LinearLayout page) {
        int white=Color.WHITE, grey=Color.rgb(160,160,160), red=Color.rgb(230,35,43);
        SharedPreferences defaults=getSharedPreferences("glyph",0);
        page.addView(text("НАСТРОЙКА ВИДЖЕТА",11,red,true),lp(-1,-2,8,8));
        page.addView(text("Изменения применяются только к этому экземпляру.\nПустые значения наследуют настройки по умолчанию.",13,grey,false),lp(-1,-2,0,14));
        city=null; note=null;
        if("weather".equals(editingWidgetKind)){city=new EditText(this);city.setSingleLine(true);city.setTextColor(white);city.setHintTextColor(grey);city.setHint("Город для погоды");city.setText(GlyphWidgetProvider.configString(this,editingWidgetId,"city",defaults.getString("city","Moscow")));city.setPadding(pad(12),0,pad(12),0);city.setBackgroundColor(Color.rgb(25,25,25));page.addView(city,lp(-1,54,0,12));}
        if("note".equals(editingWidgetKind)||"counter".equals(editingWidgetKind)){note=new EditText(this);note.setMinLines(2);note.setMaxLines(4);note.setTextColor(white);note.setHintTextColor(grey);note.setHint("counter".equals(editingWidgetKind)?"Название счётчика":"Текст заметки");note.setText(GlyphWidgetProvider.configString(this,editingWidgetId,"note","counter".equals(editingWidgetKind)?"":defaults.getString("note","")));note.setPadding(pad(12),pad(8),pad(12),pad(8));note.setBackgroundColor(Color.rgb(25,25,25));page.addView(note,lp(-1,-2,0,12));}
        android.widget.Spinner[] zones=new android.widget.Spinner[3];
        String[] zoneIds={"Europe/Moscow","Europe/London","Asia/Tokyo","Europe/Kaliningrad","Europe/Samara","Asia/Yekaterinburg","Asia/Novosibirsk","Asia/Krasnoyarsk","Asia/Irkutsk","Asia/Yakutsk","Asia/Vladivostok","Asia/Kamchatka","Europe/Minsk","Asia/Almaty","Asia/Tbilisi","Asia/Dubai","Europe/Istanbul","Europe/Paris","Europe/Berlin","Asia/Shanghai","Asia/Seoul","Asia/Kolkata","Asia/Bangkok","Australia/Sydney","America/New_York","America/Chicago","America/Los_Angeles","America/Toronto","America/Sao_Paulo","UTC"};
        String[] cities="Москва|Лондон|Токио|Калининград|Самара|Екатеринбург|Новосибирск|Красноярск|Иркутск|Якутск|Владивосток|Камчатка|Минск|Алматы|Тбилиси|Дубай|Стамбул|Париж|Берлин|Шанхай|Сеул|Дели|Бангкок|Сидней|Нью-Йорк|Чикаго|Лос-Анджелес|Торонто|Сан-Паулу|UTC".split("[|]");
        if("world".equals(editingWidgetKind)){
            for(int i=0;i<3;i++){
                zones[i]=new android.widget.Spinner(this);
                zones[i].setBackgroundColor(Color.rgb(235,235,230));
                zones[i].setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,cities));
                zones[i].setSelection(Math.max(0,java.util.Arrays.asList(zoneIds).indexOf(GlyphWidgetProvider.configString(this,editingWidgetId,"zone"+i,zoneIds[i]))));
                page.addView(zones[i],lp(-1,48,0,4));
            }
        }
        String[] apps="folder".equals(editingWidgetKind)?FolderWidget.choose(this,page,editingWidgetId):null;
        boolean timer="timer".equals(editingWidgetKind);
        boolean steps="steps".equals(editingWidgetKind);
        EditText goal=new EditText(this);
        int preset=timer?5:steps?8000:8;
        int previous=GlyphWidgetProvider.configs(this).getInt("goal."+editingWidgetId,preset);
        if(timer||steps||"water".equals(editingWidgetKind)){
            page.addView(text(timer?"ДЛИТЕЛЬНОСТЬ В МИНУТАХ":steps?"ШАГОВ В ДЕНЬ":"СТАКАНОВ В ДЕНЬ",12,grey,true));
            goal.setTextColor(white);
            goal.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
            goal.setText(String.valueOf(previous));
            page.addView(goal,lp(-1,52,0,8));
        }
        if(timer){
            if(Build.VERSION.SDK_INT>=33&&!getSystemService(android.app.NotificationManager.class).areNotificationsEnabled()){
                Button notify=button("РАЗРЕШИТЬ СИГНАЛ ТАЙМЕРА");
                page.addView(notify,lp(-1,52,0,8));
                notify.setOnClickListener(v->requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},45));
            }
            if(Build.VERSION.SDK_INT>=31&&!getSystemService(android.app.AlarmManager.class).canScheduleExactAlarms()){
                Button exact=button("ТОЧНЫЙ СИГНАЛ БЕЗ ЗАДЕРЖКИ");
                page.addView(exact,lp(-1,52,0,8));
                exact.setOnClickListener(v->{
                    try{startActivity(new Intent(Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM,android.net.Uri.parse("package:"+getPackageName())));}
                    catch(android.content.ActivityNotFoundException ex){status.setText("Настройка недоступна на устройстве");}
                });
            }
        }
        if(steps&&!Steps.hasPermission(this)){
            Button access=button("РАЗРЕШИТЬ ПОДСЧЁТ ШАГОВ");
            page.addView(access,lp(-1,52,0,8));
            access.setOnClickListener(v->requestPermissions(new String[]{Manifest.permission.ACTIVITY_RECOGNITION},41));
        }
        if("screen".equals(editingWidgetKind)&&!ScreenTime.hasAccess(this)){
            Button access=button("ДОСТУП К СТАТИСТИКЕ");
            page.addView(access,lp(-1,52,0,8));
            access.setOnClickListener(v->startActivity(new Intent(Settings.ACTION_USAGE_ACCESS_SETTINGS)));
        }
        final Switch format=isClockWidget(editingWidgetKind)?new Switch(this):null;
        if(format!=null){format.setText("24-часовой формат");format.setTextColor(white);format.setChecked(GlyphWidgetProvider.configBoolean(this,editingWidgetId,"24h",defaults.getBoolean("24h",true)));page.addView(format,lp(-1,48,0,8));}
        int defaultAccent=defaults.getInt("accent_color",DEFAULT_ACCENT);
        android.widget.Spinner theme=new android.widget.Spinner(this);
        theme.setBackgroundColor(Color.rgb(235,235,230));
        theme.setAdapter(new android.widget.ArrayAdapter<String>(this,android.R.layout.simple_spinner_dropdown_item,new String[]{"Тёмный фон","Светлый фон","Без фона"}));
        theme.setSelection(GlyphWidgetProvider.configs(this).getInt("theme."+editingWidgetId,0));
        page.addView(text("ОФОРМЛЕНИЕ",10,grey,true),lp(-1,-2,8,4));
        page.addView(theme,lp(-1,46,0,10));
        RadioGroup accent=accentPicker(GlyphWidgetProvider.configs(this).getInt("accent_color."+editingWidgetId,defaultAccent)); page.addView(text("ЦВЕТ ЭТОГО ВИДЖЕТА",10,grey,true),lp(-1,-2,8,0)); page.addView(accent,lp(-1,48,0,8));
        long[] source={GlyphWidgetProvider.configs(this).getLong("source."+editingWidgetId,-1)};
        if("calendar".equals(editingWidgetKind)){
            Button grant=button("ВЫБРАТЬ КАЛЕНДАРЬ");
            page.addView(grant,lp(-1,48,0,8));
            grant.setOnClickListener(v->{
                if(checkSelfPermission(Manifest.permission.READ_CALENDAR)!=PackageManager.PERMISSION_GRANTED)
                    requestPermissions(new String[]{Manifest.permission.READ_CALENDAR},42);
                else CalendarData.choose(this,grant,source);
            });
        }
        if(BuildConfig.DEBUG&&"media".equals(editingWidgetKind)){Button grant=button("НАСТРОИТЬ ДОСТУП К МЕДИА");page.addView(grant,lp(-1,48,0,8));grant.setOnClickListener(v->openMediaAccessSettings());}
        Button save=button("СОХРАНИТЬ ЭТОТ ВИДЖЕТ"); page.addView(save,lp(-1,52,0,8));
        save.setOnClickListener(v->{
            String selectedCity=city==null?"":city.getText().toString().trim(), selectedNote=note==null?"":note.getText().toString().trim();
            SharedPreferences cfg=GlyphWidgetProvider.configs(this);
            String previousCity=GlyphWidgetProvider.configString(this,editingWidgetId,"city",defaults.getString("city","Moscow"));
            SharedPreferences.Editor e=cfg.edit();
            if("calendar".equals(editingWidgetKind))e.putLong("source."+editingWidgetId,source[0]).remove("calendar_title."+editingWidgetId).remove("calendar_detail."+editingWidgetId);
            e.putInt("theme."+editingWidgetId,theme.getSelectedItemPosition());
            if(apps!=null)for(int i=0;i<apps.length;i++)e.putString("app"+i+"."+editingWidgetId,apps[i]);
            if(zones[0]!=null)for(int i=0;i<3;i++){
                int pos=zones[i].getSelectedItemPosition();
                e.putString("zone"+i+"."+editingWidgetId,zoneIds[pos]).putString("city"+i+"."+editingWidgetId,cities[pos].toUpperCase(java.util.Locale.ROOT));
            }
            if(goal.getParent()!=null){
                int max=timer?1440:steps?100000:99;
                int number;
                try{number=Integer.parseInt(goal.getText().toString());}catch(NumberFormatException ex){number=0;}
                if(number<1||number>max){goal.setError("Введите число от 1 до "+max);return;}
                if(number!=cfg.getInt("goal."+editingWidgetId,preset)){
                    e.putInt("goal."+editingWidgetId,number);
                    if(timer){
                        TimerWidget.cancel(this,editingWidgetId);
                        e.putBoolean("timer_running."+editingWidgetId,false).putLong("timer_remaining."+editingWidgetId,number*60L);
                    }
                }
            }
            if(city!=null){if(selectedCity.isEmpty())e.remove("city."+editingWidgetId);else e.putString("city."+editingWidgetId,selectedCity);if(!previousCity.equalsIgnoreCase(selectedCity))e.remove("weather_temp."+editingWidgetId).remove("weather_detail."+editingWidgetId);}
            if(note!=null){if(selectedNote.isEmpty())e.remove("note."+editingWidgetId);else e.putString("note."+editingWidgetId,selectedNote);}
            int selectedAccent=selectedAccent(accent); if(selectedAccent==defaultAccent)e.remove("accent_color."+editingWidgetId);else e.putInt("accent_color."+editingWidgetId,selectedAccent);
            if(format!=null)e.putBoolean("24h."+editingWidgetId,format.isChecked());
            e.apply();
            AppWidgetManager manager=AppWidgetManager.getInstance(this);
            GlyphWidgetProvider.update(this,manager,editingWidgetId,editingWidgetKind==null?"clock":editingWidgetKind);
            if("calendar".equals(editingWidgetKind))CalendarData.refresh(this);
            if(steps)Steps.read(this);
            if("weather".equals(editingWidgetKind))Weather.fetch(this,editingWidgetId);
            if(widgetSetupMode){setResult(RESULT_OK,new Intent().putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,editingWidgetId));finish();}
            else status.setText("СОХРАНЕНО  /  ЭТОТ ВИДЖЕТ ОБНОВЛЁН");
        });
        Button close=button("ЗАКРЫТЬ РЕДАКТОР"); page.addView(close,lp(-1,48,0,8)); close.setOnClickListener(v->finish());
        status=text("НАСТРОЙКИ ХРАНЯТСЯ ОТДЕЛЬНО ДЛЯ КАЖДОГО ВИДЖЕТА",10,grey,true); status.setPadding(0,pad(18),0,0); page.addView(status);
        GlyphWidgetProvider.update(this,AppWidgetManager.getInstance(this),editingWidgetId,editingWidgetKind==null?"clock":editingWidgetKind);
    }
    private void addCard(LinearLayout page,String title,String desc,String kind) { LinearLayout card=new LinearLayout(this); card.setTag(java.util.Arrays.asList("clock","metro","orbit","timer","stopwatch","world").contains(kind)?1:java.util.Arrays.asList("weather","calendar","note","quote","water","life","counter","steps").contains(kind)?2:3); card.setOrientation(LinearLayout.VERTICAL); card.setPadding(pad(14),pad(12),pad(14),pad(12)); card.setBackgroundResource(R.drawable.widget_bg); card.addView(CatalogArt.create(this,kind),lp(-1,108,0,10)); title+=("quick".equals(kind)||"media".equals(kind))?"   3×2":"   2×2"; TextView a=text(title,14,Color.WHITE,true), b=text(desc,11,Color.rgb(155,155,155),false); card.addView(a); b.setPadding(0,pad(4),0,0); card.addView(b); Button add=button("ДОБАВИТЬ НА ГЛАВНЫЙ ЭКРАН"); card.addView(add,lp(-1,46,8,0)); add.setOnClickListener(v->requestWidgetPin(kind)); page.addView(card,lp(-1,-2,0,8)); }
    private RadioGroup accentPicker(int selected) {
        String[] labels={"КРАСНЫЙ","БЕЛЫЙ","СИНИЙ"}; RadioGroup group=new RadioGroup(this); group.setOrientation(RadioGroup.HORIZONTAL);
        for(int i=0;i<ACCENTS.length;i++){RadioButton option=new RadioButton(this);option.setId(900+i);option.setTag(ACCENTS[i]);option.setText(labels[i]);option.setTextSize(9);option.setTextColor(Color.WHITE);option.setButtonTintList(android.content.res.ColorStateList.valueOf(ACCENTS[i]));group.addView(option,new RadioGroup.LayoutParams(0,pad(48),1));if(ACCENTS[i]==selected)option.setChecked(true);}
        if(group.getCheckedRadioButtonId()==-1)group.check(900); return group;
    }
    private int selectedAccent(RadioGroup group) { RadioButton checked=group.findViewById(group.getCheckedRadioButtonId()); return checked==null?DEFAULT_ACCENT:(Integer)checked.getTag(); }
    private boolean isClockWidget(String kind) { return "clock".equals(kind)||"metro".equals(kind)||"world".equals(kind); }
    private void requestWidgetPin(String kind) {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.O) { showPickerHelp(); return; }
        AppWidgetManager manager=AppWidgetManager.getInstance(this);
        android.content.ComponentName provider;
        switch(kind) {
            case "metro": provider=new android.content.ComponentName(this,MetroClockWidget.class); break;
            case "orbit": provider=new android.content.ComponentName(this,OrbitClockWidget.class); break;
            case "weather": provider=new android.content.ComponentName(this,WeatherWidget.class); break;
            case "steps": provider=new android.content.ComponentName(this,StepsWidget.class); break;
            case "battery": provider=new android.content.ComponentName(this,BatteryWidget.class); break;
            case "battery_bars": provider=new android.content.ComponentName(this,BatteryBarsWidget.class); break;
            case "screen": provider=new android.content.ComponentName(this,ScreenWidget.class); break;
            case "timer": provider=new android.content.ComponentName(this,TimerWidget.class); break;
            case "water": provider=new android.content.ComponentName(this,WaterWidget.class); break;
            case "quote": provider=new android.content.ComponentName(this,QuoteWidget.class); break;
            case "note": provider=new android.content.ComponentName(this,NoteWidget.class); break;
            case "world": provider=new android.content.ComponentName(this,WorldClockWidget.class); break;
            case "life": provider=new android.content.ComponentName(this,LifeWidget.class); break;
            case "calendar": provider=new android.content.ComponentName(this,CalendarWidget.class); break;
            case "media": provider=new android.content.ComponentName(this,MediaWidget.class); break;
            case "stopwatch": provider=new android.content.ComponentName(this,StopwatchWidget.class); break;
            case "counter": provider=new android.content.ComponentName(this,CounterWidget.class); break;
            case "volume": provider=new android.content.ComponentName(this,VolumeWidget.class); break;
            case "folder": provider=new android.content.ComponentName(this,FolderWidget.class); break;
            case "quick": provider=new android.content.ComponentName(this,QuickActionsWidget.class); break;
            default: provider=new android.content.ComponentName(this,ClockWidget.class);
        }
        if (!manager.isRequestPinAppWidgetSupported()) { showPickerHelp(); return; }
        Intent configure=new Intent(this,MainActivity.class).setAction(AppWidgetManager.ACTION_APPWIDGET_CONFIGURE).setData(android.net.Uri.parse("glyphwidgets://configure/"+kind)).putExtra("widget_kind",kind).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK|Intent.FLAG_ACTIVITY_CLEAR_TOP);
        int callbackFlags=PendingIntent.FLAG_UPDATE_CURRENT|PendingIntent.FLAG_ONE_SHOT|(Build.VERSION.SDK_INT>=31?PendingIntent.FLAG_MUTABLE:0);
        PendingIntent callback=PendingIntent.getActivity(this,kind.hashCode()^(int)System.currentTimeMillis(),configure,callbackFlags);
        if(!manager.requestPinAppWidget(provider,null,callback)){callback.cancel();showPickerHelp();}
    }
    private void showPickerHelp() {
        new AlertDialog.Builder(this).setTitle("Добавление виджета")
            .setMessage("Откройте меню виджетов на главном экране, найдите Glyph Widgets и перетащите выбранный виджет на рабочий стол.")
            .setPositiveButton("Понятно",null).show();
    }
    private String kindForProvider(String name) {
        if(name.endsWith("StopwatchWidget"))return "stopwatch";
        if(name.endsWith("CounterWidget"))return "counter";
        if(name.endsWith("VolumeWidget"))return "volume";
        if(name.endsWith("FolderWidget"))return "folder";
        if(name.endsWith("MetroClockWidget"))return "metro"; if(name.endsWith("OrbitClockWidget"))return "orbit";
        if(name.endsWith("WeatherWidget"))return "weather"; if(name.endsWith("StepsWidget"))return "steps";
        if(name.endsWith("BatteryWidget"))return "battery"; if(name.endsWith("BatteryBarsWidget"))return "battery_bars";
        if(name.endsWith("ScreenWidget"))return "screen"; if(name.endsWith("TimerWidget"))return "timer";
        if(name.endsWith("WaterWidget"))return "water"; if(name.endsWith("QuoteWidget"))return "quote";
        if(name.endsWith("NoteWidget"))return "note"; if(name.endsWith("WorldClockWidget"))return "world";
        if(name.endsWith("LifeWidget"))return "life"; if(name.endsWith("CalendarWidget"))return "calendar"; if(name.endsWith("MediaWidget"))return "media"; if(name.endsWith("QuickActionsWidget"))return "quick"; return "clock";
    }
    private void openMediaAccessSettings() {
        try { startActivity(new Intent(Settings.ACTION_NOTIFICATION_LISTENER_SETTINGS)); }
        catch(android.content.ActivityNotFoundException e) { new AlertDialog.Builder(this).setMessage("Откройте системные настройки уведомлений и включите доступ Glyph Widgets к медиасессиям.").setPositiveButton("Понятно",null).show(); }
    }
    private Button button(String label) { Button b=new Button(this); b.setText(label); b.setTextColor(Color.WHITE); b.setTextSize(12); b.setTypeface(Typeface.MONOSPACE,Typeface.BOLD); b.setBackgroundTintList(android.content.res.ColorStateList.valueOf(Color.rgb(42,42,42))); return b; }
    private LinearLayout.LayoutParams lp(int w,int h,int top,int bottom) { LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(w<0?w:pad(w),h<0?h:pad(h)); p.setMargins(0,pad(top),0,pad(bottom)); return p; }
    @Override protected void onResume() { super.onResume(); if(status!=null && ScreenTime.hasAccess(this)) { ScreenTime.read(this); status.setText("ДОСТУП К ЭКРАННОМУ ВРЕМЕНИ ВКЛЮЧЁН"); } if(status!=null&&checkSelfPermission(Manifest.permission.READ_CALENDAR)==PackageManager.PERMISSION_GRANTED)CalendarData.refresh(this); if(status!=null)MediaData.refresh(this); }
    @Override public void onRequestPermissionsResult(int requestCode,String[] permissions,int[] results) { super.onRequestPermissionsResult(requestCode,permissions,results); if(requestCode==41 && results.length>0 && results[0]==PackageManager.PERMISSION_GRANTED) { Steps.read(this); status.setText("ДАТЧИК ШАГОВ ВКЛЮЧЁН"); } if(requestCode==42&&results.length>0&&results[0]==PackageManager.PERMISSION_GRANTED){CalendarData.refresh(this);status.setText("ДОСТУП К КАЛЕНДАРЮ ВКЛЮЧЁН");} }
}
