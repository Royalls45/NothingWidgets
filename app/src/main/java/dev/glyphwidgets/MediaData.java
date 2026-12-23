package dev.glyphwidgets;

import android.appwidget.AppWidgetManager;
import android.content.ComponentName;
import android.content.Context;
import android.media.MediaMetadata;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.media.session.PlaybackState;
import android.text.TextUtils;

import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

final class MediaData {
    private static final ExecutorService EXECUTOR=Executors.newSingleThreadExecutor();
    private MediaData() {}

    static void refresh(Context context) {
        if(!BuildConfig.DEBUG)return;
        Context app=context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                MediaController controller=firstController(app);
                String title="НЕТ АКТИВНОГО ПЛЕЕРА", artist="ЗАПУСТИТЕ МУЗЫКУ";
                boolean playing=false;
                if(controller!=null) {
                    title="Без названия";
                    artist=controller.getPackageName();
                    try {
                        android.content.pm.PackageManager pm=app.getPackageManager();
                        artist=pm.getApplicationLabel(pm.getApplicationInfo(artist,0)).toString();
                    } catch(android.content.pm.PackageManager.NameNotFoundException ignored) {}
                    MediaMetadata metadata=controller.getMetadata();
                    if(metadata!=null) {
                        CharSequence t=metadata.getText(MediaMetadata.METADATA_KEY_TITLE);
                        CharSequence a=metadata.getText(MediaMetadata.METADATA_KEY_ARTIST);
                        if(TextUtils.isEmpty(t))t=metadata.getText(MediaMetadata.METADATA_KEY_DISPLAY_TITLE);
                        if(TextUtils.isEmpty(a))a=metadata.getText(MediaMetadata.METADATA_KEY_DISPLAY_SUBTITLE);
                        if(TextUtils.isEmpty(a))a=metadata.getText(MediaMetadata.METADATA_KEY_ALBUM_ARTIST);
                        if(!TextUtils.isEmpty(t))title=t.toString();
                        if(!TextUtils.isEmpty(a))artist=a.toString();
                    }
                    PlaybackState state=controller.getPlaybackState();
                    playing=isPlaying(state);
                }
                app.getSharedPreferences("glyph",Context.MODE_PRIVATE).edit().putString("media_title",title).putString("media_artist",artist).putBoolean("media_playing",playing).putBoolean("media_access",true).apply();
                updateWidgets(app);
            } catch(SecurityException denied) {
                clear(app);
            } catch(Exception ignored) {
                // Keep the last readable media state when the player briefly disconnects.
            }
        });
    }

    static void disconnected(Context context) {
        Context app=context.getApplicationContext();
        EXECUTOR.execute(() -> clear(app));
    }

    private static void clear(Context app) {
        app.getSharedPreferences("glyph",Context.MODE_PRIVATE).edit()
            .putString("media_title","НЕТ СВЯЗИ С ПЛЕЕРОМ")
            .putString("media_artist","ПРОВЕРЬТЕ ДОСТУП К УВЕДОМЛЕНИЯМ")
            .putBoolean("media_playing",false).putBoolean("media_access",false).apply();
        updateWidgets(app);
    }

    private static boolean isPlaying(PlaybackState state) {
        return state!=null && (state.getState()==PlaybackState.STATE_PLAYING ||
            state.getState()==PlaybackState.STATE_BUFFERING ||
            state.getState()==PlaybackState.STATE_CONNECTING);
    }

    static void control(Context context,String command) {
        if(!BuildConfig.DEBUG){
            android.media.AudioManager audio=context.getSystemService(android.media.AudioManager.class);
            int key="media_previous".equals(command)?android.view.KeyEvent.KEYCODE_MEDIA_PREVIOUS:
                "media_next".equals(command)?android.view.KeyEvent.KEYCODE_MEDIA_NEXT:android.view.KeyEvent.KEYCODE_MEDIA_PLAY_PAUSE;
            audio.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_DOWN,key));
            audio.dispatchMediaKeyEvent(new android.view.KeyEvent(android.view.KeyEvent.ACTION_UP,key));
            return;
        }
        Context app=context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                MediaController controller=firstController(app);
                if(controller==null){refresh(app);return;}
                MediaController.TransportControls controls=controller.getTransportControls();
                if("media_previous".equals(command))controls.skipToPrevious();
                else if("media_next".equals(command))controls.skipToNext();
                else if("media_toggle".equals(command)) {
                    PlaybackState state=controller.getPlaybackState();
                    if(isPlaying(state))controls.pause();else controls.play();
                }
                refresh(app);
            } catch(Exception ignored) {
                refresh(app);
            }
        });
    }

    private static MediaController firstController(Context context) {
        MediaSessionManager manager=(MediaSessionManager)context.getSystemService(Context.MEDIA_SESSION_SERVICE);
        List<MediaController> sessions=manager.getActiveSessions(new ComponentName(context,MediaSessionAccess.class));
        if(sessions==null||sessions.isEmpty())return null;
        MediaController best=sessions.get(0);
        int priority=0;
        for(MediaController session:sessions){
            PlaybackState state=session.getPlaybackState();
            if(state==null)continue;
            if(state.getState()==PlaybackState.STATE_PLAYING)return session;
            int rank=isPlaying(state)?2:state.getState()==PlaybackState.STATE_PAUSED?1:0;
            if(rank>priority){best=session;priority=rank;}
        }
        return best;
    }

    private static void updateWidgets(Context context) {
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        for(int id:manager.getAppWidgetIds(new ComponentName(context,MediaWidget.class)))
            GlyphWidgetProvider.update(context,manager,id,"media");
    }
}
