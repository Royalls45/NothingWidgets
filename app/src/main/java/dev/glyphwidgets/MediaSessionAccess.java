package dev.glyphwidgets;

import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

public class MediaSessionAccess extends NotificationListenerService {
    @Override public void onListenerConnected() {
        super.onListenerConnected();
        MediaData.refresh(this);
    }
    @Override public void onListenerDisconnected() {
        super.onListenerDisconnected();
        MediaData.refresh(this);
    }
    @Override public void onNotificationPosted(StatusBarNotification notification) { MediaData.refresh(this); }
    @Override public void onNotificationRemoved(StatusBarNotification notification) { MediaData.refresh(this); }
}
