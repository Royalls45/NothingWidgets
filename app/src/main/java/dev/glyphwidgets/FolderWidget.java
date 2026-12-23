package dev.glyphwidgets;

import android.app.PendingIntent;
import android.appwidget.AppWidgetManager;
import android.content.*;
import android.content.pm.*;
import android.graphics.*;
import android.graphics.drawable.Drawable;
import android.widget.*;
import java.util.*;

public class FolderWidget extends GlyphWidgetProvider {
    @Override protected String kind(){return "folder";}
    static final int[] slots={R.id.slot0,R.id.slot1,R.id.slot2,R.id.slot3};
    static String[] choose(MainActivity activity,LinearLayout page,int id){
        PackageManager pm=activity.getPackageManager();
        List<ResolveInfo> apps=new ArrayList<>(pm.queryIntentActivities(
            new Intent(Intent.ACTION_MAIN).addCategory(Intent.CATEGORY_LAUNCHER),0));
        apps.sort(new ResolveInfo.DisplayNameComparator(pm));
        String[] names=new String[apps.size()+1],keys=new String[names.length],selected=new String[4];
        names[0]="Выбрать приложение";
        keys[0]="";
        for(int i=0;i<apps.size();i++){
            ResolveInfo app=apps.get(i);
            names[i+1]=app.loadLabel(pm).toString();
            keys[i+1]=new ComponentName(app.activityInfo.packageName,app.activityInfo.name).flattenToString();
        }
        for(int i=0;i<4;i++){
            int index=i;
            int current=Math.max(0,Arrays.asList(keys).indexOf(configString(activity,id,"app"+i,"")));
            selected[i]=keys[current];
            Button button=new Button(activity);
            button.setText((i+1)+"   /   "+names[current]);
            button.setOnClickListener(v->new android.app.AlertDialog.Builder(activity)
                .setTitle("Место "+(index+1)).setItems(names,(dialog,pos)->{
                    selected[index]=keys[pos];
                    button.setText((index+1)+"   /   "+names[pos]);
                }).show());
            page.addView(button);
        }
        return selected;
    }

    static void render(Context c,RemoteViews views,int id){
        PackageManager pm=c.getPackageManager();
        for(int i=0;i<slots.length;i++){
            int slot=slots[i];
            Intent edit=new Intent(c,MainActivity.class).putExtra(AppWidgetManager.EXTRA_APPWIDGET_ID,id)
                .setData(android.net.Uri.parse("glyphwidgets://folder/"+id));
            PendingIntent click=PendingIntent.getActivity(c,id,edit,PendingIntent.FLAG_IMMUTABLE|PendingIntent.FLAG_UPDATE_CURRENT);
            views.setImageViewResource(slot,android.R.drawable.ic_input_add);
            views.setContentDescription(slot,"Выбрать приложение");
            ComponentName name=ComponentName.unflattenFromString(configString(c,id,"app"+i,""));
            if(name!=null)try{
                ActivityInfo info=pm.getActivityInfo(name,0);
                if(info.exported && info.enabled){
                    Drawable icon=info.loadIcon(pm);
                    Bitmap bitmap=Bitmap.createBitmap(128,128,Bitmap.Config.ARGB_8888);
                    icon.setBounds(0,0,128,128);
                    icon.draw(new Canvas(bitmap));
                    views.setImageViewBitmap(slot,bitmap);
                    views.setContentDescription(slot,info.loadLabel(pm));
                    click=PendingIntent.getActivity(c,id*4+i,Intent.makeMainActivity(name),PendingIntent.FLAG_IMMUTABLE);
                }
            }catch(PackageManager.NameNotFoundException ignored){}
            views.setOnClickPendingIntent(slot,click);
        }
    }
}
