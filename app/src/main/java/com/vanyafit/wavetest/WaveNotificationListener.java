package com.vanyafit.wavetest;

import android.content.ComponentName;
import android.content.Context;
import android.media.session.MediaController;
import android.media.session.MediaSessionManager;
import android.service.notification.NotificationListenerService;
import android.service.notification.StatusBarNotification;

import java.util.List;

public class WaveNotificationListener extends NotificationListenerService {
    @Override
    public void onNotificationPosted(StatusBarNotification sbn) {
        readActiveTrack();
    }

    private void readActiveTrack() {
        try {
            MediaSessionManager msm = (MediaSessionManager) getSystemService(Context.MEDIA_SESSION_SERVICE);
            List<MediaController> list = msm.getActiveSessions(new ComponentName(this, WaveNotificationListener.class));
            for (MediaController mc : list) {
                if (mc.getMetadata() != null) {
                    CharSequence title = mc.getMetadata().getText(android.media.MediaMetadata.METADATA_KEY_TITLE);
                    if (title != null) {
                        android.util.Log.d("VanyaFitWave", "Track: " + title);
                    }
                }
            }
        } catch (SecurityException ignored) {
        }
    }
}
