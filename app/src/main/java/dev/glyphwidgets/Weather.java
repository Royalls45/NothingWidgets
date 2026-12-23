package dev.glyphwidgets;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.content.SharedPreferences;
import org.json.JSONObject;
import java.net.HttpURLConnection;
import java.net.URLEncoder;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.concurrent.Executors;
import java.util.concurrent.ExecutorService;
import java.util.HashMap;
import java.util.Map;

final class Weather {
    private static final ExecutorService EXECUTOR = Executors.newSingleThreadExecutor();
    static void fetch(Context context) {
        Context app = context.getApplicationContext();
        EXECUTOR.execute(() -> {
            AppWidgetManager manager=AppWidgetManager.getInstance(app);
            int[] ids=manager.getAppWidgetIds(new ComponentName(app,WeatherWidget.class));
            SharedPreferences defaults=app.getSharedPreferences("glyph",Context.MODE_PRIVATE);
            Map<String,Snapshot> byCity=new HashMap<>();
            for(int id:ids) {
                String city=GlyphWidgetProvider.configString(app,id,"city",defaults.getString("city","Moscow"));
                try {
                    Snapshot snapshot=byCity.get(city.toLowerCase(java.util.Locale.ROOT));
                    if(snapshot==null) { snapshot=load(city); byCity.put(city.toLowerCase(java.util.Locale.ROOT),snapshot); }
                    GlyphWidgetProvider.configs(app).edit().putString("weather_temp."+id,snapshot.temperature).putString("weather_detail."+id,snapshot.detail+"  ·  "+new java.text.SimpleDateFormat("HH:mm",java.util.Locale.ROOT).format(new java.util.Date())).apply();
                    GlyphWidgetProvider.update(app,manager,id,"weather");
                } catch(Exception ignored) { /* Keep the last good snapshot visible. */ }
            }
        });
    }
    static void fetch(Context context,int widgetId) { fetch(context,widgetId,()->{}); }
    static void fetch(Context context,int widgetId,Runnable done) {
        Context app=context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                String city=GlyphWidgetProvider.configString(app,widgetId,"city",app.getSharedPreferences("glyph",Context.MODE_PRIVATE).getString("city","Moscow"));
                Snapshot snapshot=load(city);
                GlyphWidgetProvider.configs(app).edit().putString("weather_temp."+widgetId,snapshot.temperature).putString("weather_detail."+widgetId,snapshot.detail+"  ·  "+new java.text.SimpleDateFormat("HH:mm",java.util.Locale.ROOT).format(new java.util.Date())).apply();
                GlyphWidgetProvider.update(app,AppWidgetManager.getInstance(app),widgetId,"weather");
            } catch(Exception ignored) {
                if(!GlyphWidgetProvider.configs(app).contains("weather_temp."+widgetId)){
                    GlyphWidgetProvider.configs(app).edit().putString("weather_detail."+widgetId,"ПРОВЕРЬТЕ ГОРОД И СЕТЬ").apply();
                    GlyphWidgetProvider.update(app,AppWidgetManager.getInstance(app),widgetId,"weather");
                }
            } finally {done.run();}
        });
    }
    private static Snapshot load(String city) throws Exception {
        String q=URLEncoder.encode(city,StandardCharsets.UTF_8.name());
        JSONObject place=get("https://geocoding-api.open-meteo.com/v1/search?name="+q+"&count=1&language=ru&format=json").getJSONArray("results").getJSONObject(0);
        double lat=place.getDouble("latitude"),lon=place.getDouble("longitude"); String name=place.optString("name",city);
        JSONObject forecast=get("https://api.open-meteo.com/v1/forecast?latitude="+lat+"&longitude="+lon+"&current=temperature_2m,relative_humidity_2m,weather_code&daily=temperature_2m_max,temperature_2m_min&forecast_days=1&timezone=auto");
        JSONObject current=forecast.getJSONObject("current"),daily=forecast.getJSONObject("daily");
        int temp=(int)Math.round(current.getDouble("temperature_2m"));
        int high=(int)Math.round(daily.getJSONArray("temperature_2m_max").getDouble(0));
        int low=(int)Math.round(daily.getJSONArray("temperature_2m_min").getDouble(0));
        return new Snapshot(temp+"°",description(current.optInt("weather_code",0))+"  /  ↑"+high+"°  ↓"+low+"°");
    }
    private static final class Snapshot { final String temperature,detail; Snapshot(String t,String d){temperature=t;detail=d;} }
    private static JSONObject get(String address) throws Exception {
        HttpURLConnection c=(HttpURLConnection)new URL(address).openConnection(); c.setConnectTimeout(2000); c.setReadTimeout(2000); c.setRequestProperty("User-Agent","GlyphWidgets/1.0");
        try(java.io.InputStream in=c.getInputStream(); java.io.ByteArrayOutputStream out=new java.io.ByteArrayOutputStream()){ byte[] buf=new byte[4096]; int n; while((n=in.read(buf))!=-1) out.write(buf,0,n); return new JSONObject(out.toString("UTF-8")); } finally { c.disconnect(); }
    }
    private static String description(int c) { if(c==0)return "ЯСНО"; if(c<=3)return "ОБЛАЧНО"; if(c==45||c==48)return "ТУМАН"; if(c>=51&&c<=57)return "МОРОСЬ"; if(c>=61&&c<=67)return "ДОЖДЬ"; if(c>=71&&c<=77)return "СНЕГ"; if(c>=80&&c<=82)return "ЛИВЕНЬ"; if(c>=95)return "ГРОЗА"; return "ОСАДКИ"; }
}
