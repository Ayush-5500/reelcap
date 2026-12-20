package app.reelcap;

import android.service.notification.NotificationListenerService;

/** Declared only so WatchService can ask MediaSessionManager how long the current video is (to skip long-form
 *  videos). Never reads, stores or acts on notification content. */
public class MediaListener extends NotificationListenerService { }
