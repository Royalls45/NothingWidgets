package dev.glyphwidgets;

import android.service.notification.NotificationListenerService;
import android.content.ComponentName;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSession;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.os.Handler;
import android.os.Looper;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class MediaSessionAccess extends NotificationListenerService {
    private final Handler main=new Handler(Looper.getMainLooper());
    private final Map<MediaSession.Token,MediaController> observed=new HashMap<>();
    private MediaSessionManager manager;
    private boolean refreshPending;
    private final Runnable render=() -> {
        refreshPending=false;
        if(manager!=null)MediaData.refresh(this);
    };
    private final MediaSessionManager.OnActiveSessionsChangedListener changed=this::observe;
    private final MediaController.Callback callback=new MediaController.Callback(){
        @Override public void onPlaybackStateChanged(PlaybackState state){schedule();}
        @Override public void onMetadataChanged(MediaMetadata metadata){schedule();}
        @Override public void onSessionDestroyed(){reload();}
    };

    private void schedule(){
        if(manager==null||refreshPending)return;
        refreshPending=true;
        main.postDelayed(render,80);
    }

    private void reload(){
        if(manager==null)return;
        try {observe(manager.getActiveSessions(new ComponentName(this,MediaSessionAccess.class)));}
        catch(SecurityException denied){stopObserving();}
    }

    private void observe(List<MediaController> sessions){
        if(manager==null)return;
        Map<MediaSession.Token,MediaController> next=new HashMap<>();
        if(sessions!=null)for(MediaController session:sessions){
            MediaSession.Token token=session.getSessionToken();
            MediaController active=observed.remove(token);
            if(active==null){
                active=session;
                active.registerCallback(callback,main);
            }
            next.put(token,active);
        }
        for(MediaController old:observed.values())old.unregisterCallback(callback);
        observed.clear();
        observed.putAll(next);
        schedule();
    }

    @Override public void onListenerConnected() {
        super.onListenerConnected();
        if(manager!=null)stopObserving();
        manager=getSystemService(MediaSessionManager.class);
        if(manager==null)return;
        try {
            manager.addOnActiveSessionsChangedListener(changed,new ComponentName(this,MediaSessionAccess.class),main);
            reload();
        } catch(SecurityException denied){stopObserving();}
    }

    private void stopObserving(){
        if(manager==null)return;
        try {manager.removeOnActiveSessionsChangedListener(changed);}
        catch(SecurityException ignored){}
        manager=null;
        main.removeCallbacks(render);
        refreshPending=false;
        for(MediaController session:observed.values())session.unregisterCallback(callback);
        observed.clear();
        MediaData.disconnected(this);
    }
    @Override public void onListenerDisconnected() {
        stopObserving();
        super.onListenerDisconnected();
    }
    @Override public void onDestroy(){
        stopObserving();
        super.onDestroy();
    }
}
