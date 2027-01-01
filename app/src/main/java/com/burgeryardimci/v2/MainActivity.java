package com.burgeryardimci.v2;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.content.SharedPreferences;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.Settings;
import android.view.View;
import android.text.Editable;
import android.text.InputType;
import android.text.TextWatcher;
import android.widget.Button;
import android.widget.EditText;
import android.widget.CompoundButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Switch;
import android.widget.TextView;

public final class MainActivity extends Activity {
    private TextView status;
    private SharedPreferences prefs;
    private final Handler h = new Handler(Looper.getMainLooper());
    private final Runnable refresh = new Runnable() {
        @Override public void run() { update(); h.postDelayed(this, 1000); }
    };

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        prefs = getSharedPreferences(BoardService.PREFS, Context.MODE_PRIVATE);
        int pad = (int) (getResources().getDisplayMetrics().density * 18);
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setPadding(pad, pad * 2, pad, pad);

        TextView t = new TextView(this);
        t.setText("Burger Yardımcı 2");
        t.setTextSize(26);
        t.setTextColor(Color.BLACK);
        l.addView(t);

        status = new TextView(this);
        status.setTextSize(16);
        status.setPadding(0, pad / 2, 0, pad / 2);
        l.addView(status);

        Button off = new Button(this);
        off.setText("KAPAT (tekrar açmak için ikona bas)");
        off.setTextSize(18);
        off.setTextColor(Color.WHITE);
        off.setBackgroundColor(0xFFC62828);
        off.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                prefs.edit().putBoolean(BoardService.KEY_PAUSED, true).commit();
                finishAndRemoveTask();
            }
        });
        l.addView(off);
        View gap = new View(this);
        gap.setMinimumHeight(pad);
        l.addView(gap);

        Button acc = new Button(this);
        acc.setText("1) Erişilebilirlik ayarlarını aç");
        acc.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)); }
        });
        l.addView(acc);

        Button info = new Button(this);
        info.setText("İzin gri ise: Uygulama bilgisi > ⋮ > Kısıtlı ayarlara izin ver");
        info.setAllCaps(false);
        info.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName())));
            }
        });
        l.addView(info);

        TextView setH = new TextView(this);
        setH.setText("Oyun görülmezse");
        setH.setTextSize(18);
        setH.setTextColor(Color.BLACK);
        setH.setPadding(0, pad, 0, 0);
        l.addView(setH);

        Switch nOn = new Switch(this);
        nOn.setText("Hatırlatma bildirimi gönder");
        nOn.setTextSize(16);
        nOn.setChecked(prefs.getBoolean(BoardService.KEY_NOTIFY_ON, true));
        nOn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton c, boolean on) { prefs.edit().putBoolean(BoardService.KEY_NOTIFY_ON, on).apply(); }
        });
        l.addView(nOn);
        l.addView(minuteRow("Bildirim, oyun görülmeyen kaç dakika sonra:", BoardService.KEY_NOTIFY_MIN, BoardService.DEF_NOTIFY_MIN, 1, 120));

        Switch cOn = new Switch(this);
        cOn.setText("Bildirime dokunulmazsa kendi kapansın");
        cOn.setTextSize(16);
        cOn.setChecked(prefs.getBoolean(BoardService.KEY_AUTOCLOSE_ON, true));
        cOn.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton c, boolean on) { prefs.edit().putBoolean(BoardService.KEY_AUTOCLOSE_ON, on).apply(); }
        });
        l.addView(cOn);
        l.addView(minuteRow("Kapanma, oyun görülmeyen kaç dakika sonra:", BoardService.KEY_CLOSE_MIN, BoardService.DEF_CLOSE_MIN, 2, 180));

        TextView note = new TextView(this);
        note.setTextSize(13);
        note.setText("Bildirime ya da \"Açık kalsın\"a dokunursan veya bildirimi kaydırıp kapatırsan süre baştan başlar. Bildirim izni yoksa uygulama yine kapanma süresinde kendi kapanır.");
        l.addView(note);

        View gap2 = new View(this);
        gap2.setMinimumHeight(pad);
        l.addView(gap2);

        Switch any = new Switch(this);
        any.setText("Her uygulamada tara (McDonald's tanınmazsa aç)");
        any.setTextSize(16);
        any.setChecked(prefs.getBoolean(BoardService.KEY_ANY_APP, false));
        any.setOnCheckedChangeListener(new CompoundButton.OnCheckedChangeListener() {
            @Override public void onCheckedChanged(CompoundButton c, boolean on) { prefs.edit().putBoolean(BoardService.KEY_ANY_APP, on).apply(); }
        });
        l.addView(any);

        Button save = new Button(this);
        save.setText("Oyuna dönünce bir ekranı Galeri'ye kaydet");
        save.setAllCaps(false);
        save.setOnClickListener(new View.OnClickListener() {
            @Override public void onClick(View v) { prefs.edit().putLong(BoardService.KEY_SAVE_REQ, System.currentTimeMillis()).apply(); update(); }
        });
        l.addView(save);

        TextView help = new TextView(this);
        help.setTextSize(15);
        help.setPadding(0, pad, 0, 0);
        help.setText("Nasıl çalışır:\n"
                + "• Erişilebilirlik > Yüklü uygulamalar > Burger Yardımcı 2'yi aç.\n"
                + "• McDonald's'ta Burger Match'i aç. Yeşil ok en iyi hamle: oktaki taşı ok yönünde kaydır. Mavi ok ikinci seçenek.\n"
                + "• Öncelik 4'lü ve 2x2 kare. Yoksa en çok taş patlatan 3'lü. 5'li ve üstü hiç gösterilmez.\n"
                + "• Taşlar hareket ederken ok gizlenir, tahta durunca yeni ok çıkar.\n"
                + "• Oyun 10 dakika görülmezse bildirim gelir, dokunmazsan 15. dakikada kendi kapanır (süreleri yukarıdan değiştirebilirsin).\n"
                + "• KAPAT'a basınca ekranı okumayı ve ok çizmeyi tamamen bırakır. Tekrar açmak için uygulamanın ikonuna basman yeterli.");
        l.addView(help);

        ScrollView sv = new ScrollView(this);
        sv.setBackgroundColor(Color.WHITE);
        sv.addView(l);
        setContentView(sv);
        if (android.os.Build.VERSION.SDK_INT >= 33
                && checkSelfPermission("android.permission.POST_NOTIFICATIONS") != android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{"android.permission.POST_NOTIFICATIONS"}, 1);
    }

    private View minuteRow(String label, final String key, int def, final int min, final int max) {
        LinearLayout row = new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        TextView t = new TextView(this);
        t.setText(label);
        t.setTextSize(15);
        row.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        EditText e = new EditText(this);
        e.setInputType(InputType.TYPE_CLASS_NUMBER);
        e.setText(String.valueOf(prefs.getInt(key, def)));
        e.setEms(3);
        e.addTextChangedListener(new TextWatcher() {
            @Override public void beforeTextChanged(CharSequence a, int b, int c, int d) { }
            @Override public void onTextChanged(CharSequence a, int b, int c, int d) { }
            @Override public void afterTextChanged(Editable ed) {
                try {
                    int v = Integer.parseInt(ed.toString().trim());
                    if (v >= min && v <= max) prefs.edit().putInt(key, v).apply();
                } catch (NumberFormatException ignored) { }
            }
        });
        row.addView(e);
        TextView dk = new TextView(this);
        dk.setText(" dk");
        dk.setTextSize(15);
        row.addView(dk);
        return row;
    }

    @Override protected void onResume() {
        super.onResume();
        // İkona basmak = aç
        prefs.edit().putBoolean(BoardService.KEY_PAUSED, false)
                .putLong(BoardService.KEY_SEEN, System.currentTimeMillis()).apply();
        h.post(refresh);
    }
    @Override protected void onPause() { super.onPause(); h.removeCallbacks(refresh); }

    private void update() {
        String s = BoardService.running ? "Burger Yardımcı AÇIK" : "Erişilebilirlik izni kapalı (aşağıdaki 1. adımdan aç)";
        s += "\nSon görülen uygulama: " + prefs.getString(BoardService.KEY_LAST_PKG, "-");
        s += "\nDurum: " + prefs.getString(BoardService.KEY_LAST_STATE, "-");
        status.setText(s);
        status.setTextColor(BoardService.running ? 0xFF1B5E20 : 0xFFB71C1C);
    }
}
