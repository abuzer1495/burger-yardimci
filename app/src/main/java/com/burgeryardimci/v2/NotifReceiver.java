package com.burgeryardimci.v2;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;

/** Bildirimdeki "Kapat" ve "Açık kalsın" düğmeleri. */
public final class NotifReceiver extends BroadcastReceiver {
    static final String ACTION_OFF = "com.burgeryardimci.v2.KAPAT";
    static final String ACTION_KEEP = "com.burgeryardimci.v2.ACIK_KALSIN";

    @Override public void onReceive(Context c, Intent i) {
        android.content.SharedPreferences p = c.getSharedPreferences(BoardService.PREFS, Context.MODE_PRIVATE);
        if (ACTION_OFF.equals(i.getAction())) {
            p.edit().putBoolean(BoardService.KEY_PAUSED, true).apply();
            Notif.cancelAll(c);
        } else if (ACTION_KEEP.equals(i.getAction())) {
            p.edit().putLong(BoardService.KEY_SEEN, System.currentTimeMillis()).apply();
            Notif.nm(c).cancel(Notif.ID_REMIND);
        }
    }
}
