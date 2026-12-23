package dev.widgetcheck;

import android.app.Activity;
import android.appwidget.*;
import android.content.*;
import android.graphics.*;
import android.os.*;
import android.util.Log;
import android.view.*;
import android.widget.*;
import java.util.*;
import java.io.*;

public class Check extends Activity {
    final Handler handler=new Handler(Looper.getMainLooper());
    final ArrayList<AppWidgetProviderInfo> widgets=new ArrayList<>();
    AppWidgetHost host;
    AppWidgetManager manager;
    AppWidgetHostView view;
    int index,failures,id;
    String name;
    FrameLayout root;

    @Override public void onCreate(Bundle b){
        super.onCreate(b);
        root=new FrameLayout(this);
        setContentView(root);
        host=new AppWidgetHost(this,918);
        manager=AppWidgetManager.getInstance(this);
        host.deleteHost();
        host.startListening();
        for(AppWidgetProviderInfo info:manager.getInstalledProviders())
            if(info.provider.getPackageName().equals("dev.glyphwidgets"))widgets.add(info);
        widgets.sort(Comparator.comparing(info->info.provider.getClassName()));
        Log.i("GlyphCheck","FOUND "+widgets.size());
        next();
    }
    void next(){
        if(index==widgets.size()){
            Log.i("GlyphCheck","DONE total="+index+" failures="+failures);
            host.stopListening();
            host.deleteHost();
            return;
        }
        AppWidgetProviderInfo info=widgets.get(index++);
        name=info.provider.getShortClassName();
        try{
            id=host.allocateAppWidgetId();
            if(!manager.bindAppWidgetIdIfAllowed(id,info.provider))throw new Exception("binding denied");
            view=host.createView(this,id,info);
            root.removeAllViews();
            root.addView(view);
            size(260,160);
            handler.postDelayed(()->inspect(false),1300);
        }catch(Exception e){fail(e);}
    }
    void size(int w,int h){
        float density=getResources().getDisplayMetrics().density;
        view.setLayoutParams(new FrameLayout.LayoutParams(Math.round(w*density),Math.round(h*density),Gravity.CENTER));
        view.updateAppWidgetSize(new Bundle(),w,h,w,h);
    }
    void fail(Exception e){
        failures++;
        Log.e("GlyphCheck","FAIL "+name,e);
        handler.postDelayed(this::next,100);
    }
    int res(String key)throws Exception{
        return getPackageManager().getResourcesForApplication("dev.glyphwidgets").getIdentifier(key,"id","dev.glyphwidgets");
    }
    String value()throws Exception{
        return ((TextView)view.findViewById(res("widget_value"))).getText().toString();
    }
    void inspect(boolean compact){
        try{
            Bitmap bitmap=Bitmap.createBitmap(view.getWidth(),view.getHeight(),Bitmap.Config.ARGB_8888);
            view.draw(new Canvas(bitmap));
            try(FileOutputStream file=openFileOutput(name.substring(1)+(compact?"-small":"")+".png",MODE_PRIVATE)){
                bitmap.compress(Bitmap.CompressFormat.PNG,100,file);
            }
            bitmap.recycle();
            if(view.findViewById(res("widget_root"))==null)throw new Exception("RemoteViews failed to inflate");
            TextView label=view.findViewById(res("widget_label"));
            if(label.getText().length()==0||label.getText().toString().equals("ЧАСЫ / GLYPH"))throw new Exception("initial layout only");
            Log.i("GlyphCheck","RENDER "+name+" compact="+compact+" "+label.getText()+" "+value());
            if(!compact){
                size(name.contains("Quick")?190:148,110);
                handler.postDelayed(()->inspect(true),450);
                return;
            }
            if(name.matches("\\.(Timer|Water|Counter|Stopwatch|Quote)Widget")){
                String before=value();
                int key=res(name.contains("Quote")?"widget_root":"action_main");
                if(!view.findViewById(key).performClick())throw new Exception("click not bound");
                handler.postDelayed(()->{
                    try{
                        if(name.matches("\\.(Timer|Stopwatch)Widget")){
                            Chronometer clock=view.findViewById(res("widget_chronometer"));
                            if(!clock.isShown()||!clock.getText().toString().contains(":"))throw new Exception("no active clock");
                            view.findViewById(res("action_left")).performClick();
                        }else if(before.equals(value()))throw new Exception("no change after click");
                        Log.i("GlyphCheck","CLICK "+name+" "+value());
                        next();
                    }catch(Exception e){fail(e);}
                },1200);
            }else next();
        }catch(Exception e){fail(e);}
    }
}