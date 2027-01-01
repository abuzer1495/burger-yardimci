package com.burgeryardimci.v2;

import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Context;
import android.content.Intent;
import android.graphics.drawable.Icon;

/** Hatırlatma ve "kapandı" bildirimleri. */
final class Notif {
    static final String CH = "hatirlatma";
    static final int ID_REMIND = 1, ID_CLOSED = 2;

    static NotificationManager nm(Context c) {
        NotificationManager m = (NotificationManager) c.getSystemService(Context.NOTIFICATION_SERVICE);
        if (m.getNotificationChannel(CH) == null) {
            NotificationChannel ch = new NotificationChannel(CH, "Hatırlatmalar", NotificationManager.IMPORTANCE_HIGH);
            ch.setDescription("Oyun uzun süre görülmezse haber verir");
            m.createNotificationChannel(ch);
        }
        return m;
    }

    static boolean canPost(Context c) { return nm(c).areNotificationsEnabled(); }

    private static PendingIntent bc(Context c, String action, int req) {
        Intent i = new Intent(c, NotifReceiver.class).setAction(action);
        return PendingIntent.getBroadcast(c, req, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    private static PendingIntent openApp(Context c) {
        Intent i = new Intent(c, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_NEW_TASK);
        return PendingIntent.getActivity(c, 10, i, PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    static boolean remind(Context c, int idleMin, int closeMin, boolean autoClose) {
        if (!canPost(c)) return false;
        String text = autoClose
                ? idleMin + " dakikadır oyun görülmedi. Dokunmazsan " + closeMin + ". dakikada kendi kapanacak."
                : idleMin + " dakikadır oyun görülmedi. Kapatmak ister misin?";
        Icon ic = Icon.createWithResource(c, R.drawable.ic_stat);
        Notification n = new Notification.Builder(c, CH)
                .setSmallIcon(ic)
                .setContentTitle("Burger Yardımcı hâlâ açık")
                .setContentText(text)
                .setStyle(new Notification.BigTextStyle().bigText(text))
                .setContentIntent(openApp(c))
                .setDeleteIntent(bc(c, NotifReceiver.ACTION_KEEP, 2))
                .addAction(new Notification.Action.Builder(ic, "Kapat", bc(c, NotifReceiver.ACTION_OFF, 1)).build())
                .addAction(new Notification.Action.Builder(ic, "Açık kalsın", bc(c, NotifReceiver.ACTION_KEEP, 3)).build())
                .setAutoCancel(true)
                .build();
        nm(c).notify(ID_REMIND, n);
        return true;
    }

    static void closed(Context c) {
        nm(c).cancel(ID_REMIND);
        if (!canPost(c)) return;
        Notification n = new Notification.Builder(c, CH)
                .setSmallIcon(Icon.createWithResource(c, R.drawable.ic_stat))
                .setContentTitle("Burger Yardımcı kapandı")
                .setContentText("Oyun görülmediği için kendi kapandı. Açmak için dokun.")
                .setContentIntent(openApp(c))
                .setAutoCancel(true)
                .build();
        nm(c).notify(ID_CLOSED, n);
    }

    static void cancelAll(Context c) {
        NotificationManager m = nm(c);
        m.cancel(ID_REMIND);
        m.cancel(ID_CLOSED);
    }
}
