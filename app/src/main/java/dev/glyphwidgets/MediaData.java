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
        Context app=context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                MediaController controller=firstController(app);
                String title="НЕТ АКТИВНОГО ПЛЕЕРА", artist="ОТКРОЙТЕ МУЗЫКУ ДЛЯ НАСТРОЙКИ";
                boolean playing=false;
                if(controller!=null) {
                    MediaMetadata metadata=controller.getMetadata();
                    if(metadata!=null) {
                        CharSequence t=metadata.getText(MediaMetadata.METADATA_KEY_TITLE);
                        CharSequence a=metadata.getText(MediaMetadata.METADATA_KEY_ARTIST);
                        if(!TextUtils.isEmpty(t))title=t.toString();
                        if(!TextUtils.isEmpty(a))artist=a.toString();
                    }
                    PlaybackState state=controller.getPlaybackState();
                    playing=state!=null&&state.getState()==PlaybackState.STATE_PLAYING;
                }
                app.getSharedPreferences("glyph",Context.MODE_PRIVATE).edit().putString("media_title",title).putString("media_artist",artist).putBoolean("media_playing",playing).putBoolean("media_access",true).apply();
                updateWidgets(app);
            } catch(SecurityException denied) {
                app.getSharedPreferences("glyph",Context.MODE_PRIVATE).edit().putString("media_title","ДОСТУП НЕ ВКЛЮЧЁН").putString("media_artist","РАЗРЕШИТЕ ДОСТУП К МЕДИА").putBoolean("media_playing",false).putBoolean("media_access",false).apply();
                updateWidgets(app);
            } catch(Exception ignored) {
                // Keep the last readable media state when the player briefly disconnects.
            }
        });
    }

    static void control(Context context,String command) {
        Context app=context.getApplicationContext();
        EXECUTOR.execute(() -> {
            try {
                MediaController controller=firstController(app);
                if(controller==null)return;
                MediaController.TransportControls controls=controller.getTransportControls();
                if("media_previous".equals(command))controls.skipToPrevious();
                else if("media_next".equals(command))controls.skipToNext();
                else if("media_toggle".equals(command)) {
                    PlaybackState state=controller.getPlaybackState();
                    if(state!=null&&state.getState()==PlaybackState.STATE_PLAYING)controls.pause();else controls.play();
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
        return sessions==null||sessions.isEmpty()?null:sessions.get(0);
    }

    private static void updateWidgets(Context context) {
        AppWidgetManager manager=AppWidgetManager.getInstance(context);
        for(int id:manager.getAppWidgetIds(new ComponentName(context,MediaWidget.class)))
            GlyphWidgetProvider.update(context,manager,id,"media");
    }
}
