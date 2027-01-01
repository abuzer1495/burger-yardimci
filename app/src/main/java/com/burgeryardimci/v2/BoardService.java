package com.burgeryardimci.v2;

import android.accessibilityservice.AccessibilityService;
import android.content.ContentValues;
import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Bitmap;
import android.graphics.ColorSpace;
import android.graphics.PixelFormat;
import android.graphics.Rect;
import android.graphics.RectF;
import android.hardware.HardwareBuffer;
import android.net.Uri;
import android.os.Build;
import android.os.Handler;
import android.os.Looper;
import android.os.SystemClock;
import android.provider.MediaStore;
import android.view.Display;
import android.view.Gravity;
import android.view.WindowManager;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.view.accessibility.AccessibilityWindowInfo;

import java.io.OutputStream;
import java.util.Arrays;
import java.util.List;

public final class BoardService extends AccessibilityService {
    static final String PREFS = "ayarlar";
    static final String KEY_PAUSED = "durdu";
    static final String KEY_ANY_APP = "her_uygulama";
    static final String KEY_LAST_PKG = "son_paket";
    static final String KEY_LAST_STATE = "son_durum";
    static final String KEY_SAVE_REQ = "kaydet_istek";
    static final String KEY_SEEN = "kullanici_gordu";   // bildirime/uygulamaya dokunuldu
    static final String KEY_NOTIFY_ON = "bildirim_acik";
    static final String KEY_NOTIFY_MIN = "bildirim_dk";
    static final String KEY_AUTOCLOSE_ON = "oto_kapat_acik";
    static final String KEY_CLOSE_MIN = "kapat_dk";
    static final int DEF_NOTIFY_MIN = 10, DEF_CLOSE_MIN = 15;
    static final long INTERVAL_MS = 380;

    static volatile boolean running;

    private final Handler h = new Handler(Looper.getMainLooper());
    private WindowManager wm;
    private OverlayView overlay;
    private SharedPreferences prefs;
    private Recognizer.Grid grid;
    private int gridW, gridH;
    private int[][] lastBoard;
    private int stableCount;
    private String shownKey;
    private boolean busy;
    private long lastSaveReq;
    private long lastGameMs;      // oyun en son ne zaman görüldü (elapsedRealtime)
    private boolean reminded;

    // Kapat/aç: uygulamadaki düğme ve ikon bu ayarı değiştirir
    private final SharedPreferences.OnSharedPreferenceChangeListener prefListener =
            new SharedPreferences.OnSharedPreferenceChangeListener() {
                @Override public void onSharedPreferenceChanged(SharedPreferences sp, String key) {
                    if (KEY_PAUSED.equals(key)) applyPaused();
                    else if (KEY_SEEN.equals(key)) { lastGameMs = SystemClock.elapsedRealtime(); reminded = false; }
                }
            };

    private void applyPaused() {
        h.removeCallbacks(tick);
        if (prefs.getBoolean(KEY_PAUSED, false)) {
            reset(null);
            grid = null;
            overlay.setVisibility(android.view.View.GONE);
            Notif.nm(this).cancel(Notif.ID_REMIND);
            if (!"Oyun görülmediği için kendi kapandı".equals(prefs.getString(KEY_LAST_STATE, ""))) state("Kapalı");
        } else {
            overlay.setVisibility(android.view.View.VISIBLE);
            lastGameMs = SystemClock.elapsedRealtime();
            reminded = false;
            Notif.nm(this).cancel(Notif.ID_CLOSED);
            state("Açık, oyun bekleniyor");
            h.post(tick);
        }
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            h.removeCallbacks(this);
            loop();
            h.postDelayed(this, INTERVAL_MS);
        }
    };

    @Override protected void onServiceConnected() {
        running = true;
        prefs = getSharedPreferences(PREFS, Context.MODE_PRIVATE);
        lastSaveReq = prefs.getLong(KEY_SAVE_REQ, 0);
        wm = (WindowManager) getSystemService(WINDOW_SERVICE);
        overlay = new OverlayView(this);
        WindowManager.LayoutParams lp = new WindowManager.LayoutParams(
                WindowManager.LayoutParams.MATCH_PARENT, WindowManager.LayoutParams.MATCH_PARENT,
                WindowManager.LayoutParams.TYPE_ACCESSIBILITY_OVERLAY,
                WindowManager.LayoutParams.FLAG_NOT_FOCUSABLE | WindowManager.LayoutParams.FLAG_NOT_TOUCHABLE
                        | WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN | WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
                PixelFormat.TRANSLUCENT);
        lp.gravity = Gravity.TOP | Gravity.START;
        if (Build.VERSION.SDK_INT >= 28)
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_SHORT_EDGES;
        wm.addView(overlay, lp);
        prefs.registerOnSharedPreferenceChangeListener(prefListener);
        applyPaused();
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) { }
    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        running = false;
        h.removeCallbacksAndMessages(null);
        if (prefs != null) prefs.unregisterOnSharedPreferenceChangeListener(prefListener);
        try { if (overlay != null) wm.removeView(overlay); } catch (Exception ignored) { }
        super.onDestroy();
    }

    private void state(String s) { prefs.edit().putString(KEY_LAST_STATE, s).apply(); }

    private void reset(String msg) {
        lastBoard = null; stableCount = 0; shownKey = null;
        overlay.clear(msg);
    }

    /** Öndeki uygulamanın penceresi (Android 14+ ile yalnız onun görüntüsü alınır, oklar karışmaz). */
    private AccessibilityWindowInfo appWindow() {
        List<AccessibilityWindowInfo> ws = getWindows();
        AccessibilityWindowInfo best = null;
        for (AccessibilityWindowInfo w : ws) {
            if (w.getType() != AccessibilityWindowInfo.TYPE_APPLICATION) continue;
            if (w.isActive() || w.isFocused()) return w;
            if (best == null) best = w;
        }
        return best;
    }

    /** Oyun uzun süre görülmezse önce bildirim, sonra otomatik kapanma. */
    private boolean checkIdle() {
        long idleMin = (SystemClock.elapsedRealtime() - lastGameMs) / 60000L;
        boolean notifyOn = prefs.getBoolean(KEY_NOTIFY_ON, true);
        boolean autoClose = prefs.getBoolean(KEY_AUTOCLOSE_ON, true);
        int nMin = prefs.getInt(KEY_NOTIFY_MIN, DEF_NOTIFY_MIN);
        int cMin = prefs.getInt(KEY_CLOSE_MIN, DEF_CLOSE_MIN);
        if (notifyOn && cMin <= nMin) cMin = nMin + 1; // kapanma her zaman bildirimden sonra
        if (notifyOn && !reminded && idleMin >= nMin) {
            reminded = true;
            Notif.remind(this, nMin, cMin, autoClose); // izin yoksa gönderilemez, kapanma yine çalışır
        }
        if (autoClose && idleMin >= cMin) {
            state("Oyun görülmediği için kendi kapandı");
            prefs.edit().putBoolean(KEY_PAUSED, true).apply();
            Notif.closed(this);
            return true;
        }
        return false;
    }

    private void gameSeen() {
        lastGameMs = SystemClock.elapsedRealtime();
        if (reminded) { reminded = false; Notif.nm(this).cancel(Notif.ID_REMIND); }
    }

    private void loop() {
        if (busy) return;
        if (prefs.getBoolean(KEY_PAUSED, false)) return;
        if (checkIdle()) return;
        AccessibilityWindowInfo win = appWindow();
        String pkg = null;
        if (win != null) {
            AccessibilityNodeInfo root = win.getRoot();
            if (root != null && root.getPackageName() != null) pkg = root.getPackageName().toString();
        }
        if (pkg != null && !pkg.equals(getPackageName())) prefs.edit().putString(KEY_LAST_PKG, pkg).apply();
        boolean anyApp = prefs.getBoolean(KEY_ANY_APP, false);
        if (!anyApp && (pkg == null || !pkg.toLowerCase().contains("mcdonald"))) {
            reset(null); state("McDonald's açık değil"); return;
        }
        busy = true;
        final Rect bounds = new Rect();
        if (Build.VERSION.SDK_INT >= 34 && win != null) {
            win.getBoundsInScreen(bounds);
            takeScreenshotOfWindow(win.getId(), getMainExecutor(), new TakeScreenshotCallback() {
                @Override public void onSuccess(ScreenshotResult r) { handle(r, bounds); }
                @Override public void onFailure(int code) { busy = false; state("Ekran alınamadı (" + code + ")"); }
            });
        } else {
            // eski Android: tüm ekran; kendi oklarımız görüntüye girmesin diye kısa süre gizle
            overlay.setVisibility(android.view.View.INVISIBLE);
            h.postDelayed(new Runnable() {
                @Override public void run() {
                    takeScreenshot(Display.DEFAULT_DISPLAY, getMainExecutor(), new TakeScreenshotCallback() {
                        @Override public void onSuccess(ScreenshotResult r) { overlay.setVisibility(android.view.View.VISIBLE); handle(r, null); }
                        @Override public void onFailure(int code) { overlay.setVisibility(android.view.View.VISIBLE); busy = false; state("Ekran alınamadı (" + code + ")"); }
                    });
                }
            }, 60);
        }
    }

    private void handle(ScreenshotResult r, Rect bounds) {
        try {
            HardwareBuffer hb = r.getHardwareBuffer();
            ColorSpace cs = r.getColorSpace();
            Bitmap hw = Bitmap.wrapHardwareBuffer(hb, cs);
            hb.close();
            if (hw == null) { state("Görüntü çözülemedi"); return; }
            Bitmap bmp = hw.copy(Bitmap.Config.ARGB_8888, false);
            hw.recycle();
            int w = bmp.getWidth(), hgt = bmp.getHeight();
            if (bounds == null || bounds.isEmpty()) bounds = new Rect(0, 0, w, hgt);
            int[] px = new int[w * hgt];
            bmp.getPixels(px, 0, w, 0, 0, w, hgt);
            maybeSave(bmp);
            bmp.recycle();
            process(px, w, hgt, bounds);
        } catch (Throwable t) {
            state("Hata: " + t.getClass().getSimpleName());
        } finally {
            busy = false;
        }
    }

    private void maybeSave(Bitmap bmp) {
        long req = prefs.getLong(KEY_SAVE_REQ, 0);
        if (req == lastSaveReq) return;
        lastSaveReq = req;
        try {
            ContentValues v = new ContentValues();
            v.put(MediaStore.Images.Media.DISPLAY_NAME, "burger_tahta_" + System.currentTimeMillis() + ".png");
            v.put(MediaStore.Images.Media.MIME_TYPE, "image/png");
            v.put(MediaStore.Images.Media.RELATIVE_PATH, "Pictures/BurgerYardimci");
            Uri u = getContentResolver().insert(MediaStore.Images.Media.EXTERNAL_CONTENT_URI, v);
            if (u != null) {
                OutputStream os = getContentResolver().openOutputStream(u);
                bmp.compress(Bitmap.CompressFormat.PNG, 100, os);
                os.close();
                state("Görüntü Galeri > BurgerYardimci klasörüne kaydedildi");
            }
        } catch (Exception e) { state("Kaydedilemedi: " + e.getMessage()); }
    }

    private void process(int[] px, int w, int hgt, Rect bounds) {
        if (prefs.getBoolean(KEY_PAUSED, false)) return;
        if (grid == null || gridW != w || gridH != hgt) {
            grid = Recognizer.findGrid(px, w, hgt);
            gridW = w; gridH = hgt;
            if (grid == null) { reset(null); state("Tahta bulunamadı"); return; }
        }
        Recognizer.Result res = Recognizer.read(px, w, hgt, grid);
        if (res != null && res.unknownCount <= 12) gameSeen();
        if (res == null || res.unknownCount > 0) {
            // animasyon sürüyor ya da ızgara kaydı: okları gizle, ızgarayı tekrar ara
            if (res != null && res.unknownCount > 12) grid = null;
            reset(null);
            state(res == null ? "Tahta bulunamadı" : "Taşlar hareket ediyor");
            return;
        }
        if (lastBoard != null && Arrays.deepEquals(lastBoard, res.board)) stableCount++;
        else { stableCount = 0; lastBoard = res.board; if (shownKey != null) { shownKey = null; overlay.clear(null); } }
        if (stableCount < 1) return; // iki kare üst üste aynı olsun
        String key = Arrays.deepToString(res.board);
        if (key.equals(shownKey)) return;
        shownKey = key;

        List<Solver.Move> moves = Solver.rank(res.board);
        Solver.Move best = null, second = null;
        for (Solver.Move m : moves) {
            if (m.forbidden) continue;
            if (best == null) best = m; else if (second == null) { second = m; break; }
        }
        float sx = bounds.width() / (float) w, sy = bounds.height() / (float) hgt;
        if (best == null) { overlay.clear("Güvenli hamle yok"); state("Güvenli hamle yok"); return; }
        OverlayView.Arrow a = arrow(best, res.grid, bounds, sx, sy, true);
        OverlayView.Arrow b = second != null ? arrow(second, res.grid, bounds, sx, sy, false) : null;
        String st = best.label();
        overlay.show(a, b, st);
        state("Gösterilen: " + st);
    }

    private static OverlayView.Arrow arrow(Solver.Move m, Recognizer.Grid g, Rect bd, float sx, float sy, boolean primary) {
        // Taşı patlayacağı yere doğru kaydır: (r1,c1)'deki taş (r2,c2)'ye gidip eşleşiyorsa ok 1->2
        boolean oneToTwo = m.firstCells.contains(m.r2 * Recognizer.COLS + m.c2);
        int fr = oneToTwo ? m.r1 : m.r2, fc = oneToTwo ? m.c1 : m.c2;
        int tr = oneToTwo ? m.r2 : m.r1, tc = oneToTwo ? m.c2 : m.c1;
        OverlayView.Arrow a = new OverlayView.Arrow();
        a.x1 = bd.left + g.cx(fc) * sx; a.y1 = bd.top + g.cy(fr) * sy;
        a.x2 = bd.left + g.cx(tc) * sx; a.y2 = bd.top + g.cy(tr) * sy;
        a.tileW = g.tileW * sx;
        a.a = new RectF(bd.left + g.left(fc) * sx, bd.top + g.top(fr) * sy,
                bd.left + (g.left(fc) + g.tileW) * sx, bd.top + (g.top(fr) + g.tileH) * sy);
        a.b = new RectF(bd.left + g.left(tc) * sx, bd.top + g.top(tr) * sy,
                bd.left + (g.left(tc) + g.tileW) * sx, bd.top + (g.top(tr) + g.tileH) * sy);
        a.label = m.label();
        a.primary = primary;
        return a;
    }
}
