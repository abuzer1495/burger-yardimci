package com.burgeryardimci.v2;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

/** Tahtayı ekran görüntüsünden okur. Android'e bağlı değil, masaüstünde de test edilir. */
public final class Recognizer {
    public static final int ROWS = 7, COLS = 5;
    public static final int UNKNOWN = -1;
    // 0 dondurma, 1 patates, 2 içecek, 3 burger
    public static final String[] NAMES = {"Dondurma", "Patates", "İçecek", "Burger"};

    /** Izgara geometrisi (görüntü pikseli). */
    public static final class Grid {
        public final float x0, y0, pitchX, pitchY, tileW, tileH;
        Grid(float x0, float y0, float px, float py, float tw, float th) {
            this.x0 = x0; this.y0 = y0; this.pitchX = px; this.pitchY = py; this.tileW = tw; this.tileH = th;
        }
        public float left(int c) { return x0 + c * pitchX; }
        public float top(int r) { return y0 + r * pitchY; }
        public float cx(int c) { return left(c) + tileW / 2f; }
        public float cy(int r) { return top(r) + tileH / 2f; }
    }

    public static final class Result {
        public Grid grid;
        public int[][] board;     // [satır][sütun]
        public int unknownCount;
        public float worstDist;
    }

    // Ekran görüntüsünden ölçülen sınıf merkezleri: red, white, brown, green, beige, yellow
    static final float[][] CENTROIDS = {
        {0.000f, 0.272f, 0.000f, 0.000f, 0.165f, 0.501f}, // dondurma
        {0.333f, 0.007f, 0.000f, 0.000f, 0.052f, 0.460f}, // patates
        {0.000f, 0.217f, 0.000f, 0.000f, 0.027f, 0.618f}, // içecek
        {0.000f, 0.008f, 0.199f, 0.086f, 0.181f, 0.386f}, // burger
    };
    static final float MAX_DIST = 0.12f;

    static boolean isYellow(int p) {
        int r = (p >> 16) & 255, g = (p >> 8) & 255, b = p & 255;
        return r > 215 && g > 145 && g < 225 && b < 100;
    }

    /** Sarı taş karelerini bulup düzenli 5x7 ızgara çıkarır. Bulamazsa null. */
    public static Grid findGrid(int[] px, int w, int h) {
        final int sw = 240;
        final float s = w / (float) sw;
        final int sh = (int) (h / s);
        boolean[] m = new boolean[sw * sh];
        for (int y = 0; y < sh; y++) {
            int iy = Math.min(h - 1, (int) (y * s));
            for (int x = 0; x < sw; x++) {
                int ix = Math.min(w - 1, (int) (x * s));
                m[y * sw + x] = isYellow(px[iy * w + ix]);
            }
        }
        boolean[] seen = new boolean[sw * sh];
        int[] stack = new int[sw * sh];
        List<float[]> boxes = new ArrayList<>();
        for (int i = 0; i < sw * sh; i++) {
            if (!m[i] || seen[i]) continue;
            int sp = 0; stack[sp++] = i; seen[i] = true;
            int x0 = sw, x1 = -1, y0 = sh, y1 = -1;
            while (sp > 0) {
                int k = stack[--sp];
                int cx = k % sw, cy = k / sw;
                if (cx < x0) x0 = cx; if (cx > x1) x1 = cx; if (cy < y0) y0 = cy; if (cy > y1) y1 = cy;
                if (cx + 1 < sw && m[k + 1] && !seen[k + 1]) { seen[k + 1] = true; stack[sp++] = k + 1; }
                if (cx > 0 && m[k - 1] && !seen[k - 1]) { seen[k - 1] = true; stack[sp++] = k - 1; }
                if (cy + 1 < sh && m[k + sw] && !seen[k + sw]) { seen[k + sw] = true; stack[sp++] = k + sw; }
                if (cy > 0 && m[k - sw] && !seen[k - sw]) { seen[k - sw] = true; stack[sp++] = k - sw; }
            }
            int bw = x1 - x0 + 1, bh = y1 - y0 + 1;
            if (bw > sw * 0.08 && bw < sw * 0.35 && bw / (float) bh > 0.8f && bw / (float) bh < 1.25f)
                boxes.add(new float[]{x0 * s, y0 * s, bw * s, bh * s});
        }
        if (boxes.size() < 15) return null;
        float[] ws = new float[boxes.size()], hs = new float[boxes.size()];
        for (int i = 0; i < ws.length; i++) { ws[i] = boxes.get(i)[2]; hs[i] = boxes.get(i)[3]; }
        float mw = median(ws), mh = median(hs);
        List<Float> cxs = new ArrayList<>(), cys = new ArrayList<>();
        for (float[] b : boxes) {
            if (Math.abs(b[2] - mw) > mw * 0.2f || Math.abs(b[3] - mh) > mh * 0.2f) continue;
            cxs.add(b[0] + b[2] / 2f); cys.add(b[1] + b[3] / 2f);
        }
        float[] colC = clusters(cxs, mw / 2f), rowC = clusters(cys, mh / 2f);
        if (colC.length != COLS || rowC.length != ROWS) return null;
        float px2 = (colC[COLS - 1] - colC[0]) / (COLS - 1);
        float py2 = (rowC[ROWS - 1] - rowC[0]) / (ROWS - 1);
        if (px2 < mw || py2 < mh || px2 > mw * 1.4f || py2 > mh * 1.4f) return null;
        return new Grid(colC[0] - mw / 2f, rowC[0] - mh / 2f, px2, py2, mw, mh);
    }

    static float median(float[] a) { float[] b = a.clone(); Arrays.sort(b); return b[b.length / 2]; }

    static float[] clusters(List<Float> vals, float gap) {
        float[] v = new float[vals.size()];
        for (int i = 0; i < v.length; i++) v[i] = vals.get(i);
        Arrays.sort(v);
        List<Float> out = new ArrayList<>();
        float sum = v[0]; int n = 1;
        for (int i = 1; i < v.length; i++) {
            if (v[i] - v[i - 1] < gap) { sum += v[i]; n++; }
            else { out.add(sum / n); sum = v[i]; n = 1; }
        }
        out.add(sum / n);
        float[] r = new float[out.size()];
        for (int i = 0; i < r.length; i++) r[i] = out.get(i);
        return r;
    }

    static float[] features(int[] px, int w, int h, float bx, float by, float bw, float bh) {
        final float p = 0.18f;
        int xa = Math.max(0, (int) (bx + bw * p)), xb = Math.min(w, (int) (bx + bw * (1 - p)));
        int ya = Math.max(0, (int) (by + bh * p)), yb = Math.min(h, (int) (by + bh * (1 - p)));
        int step = Math.max(1, (xb - xa) / 60);
        int n = 0, red = 0, white = 0, brown = 0, green = 0, beige = 0, yel = 0;
        for (int y = ya; y < yb; y += step) {
            for (int x = xa; x < xb; x += step) {
                int c = px[y * w + x];
                int r = (c >> 16) & 255, g = (c >> 8) & 255, b = c & 255;
                n++;
                boolean isRed = r > 170 && g < 90 && b < 90;
                if (isRed) red++;
                if (Math.min(r, Math.min(g, b)) > 200) white++;
                if (r > 90 && r < 200 && g < 140 && b < 90 && r - g > 30 && !isRed) brown++;
                if (g > r + 10 && g > b + 20) green++;
                if (r > 200 && g > 150 && g < 215 && b > 100 && b < 190) beige++;
                if (isYellow(c)) yel++;
            }
        }
        if (n == 0) return null;
        return new float[]{red / (float) n, white / (float) n, brown / (float) n, green / (float) n, beige / (float) n, yel / (float) n};
    }

    public static Result read(int[] px, int w, int h, Grid known) {
        Grid g = known != null ? known : findGrid(px, w, h);
        if (g == null) return null;
        Result res = new Result();
        res.grid = g;
        res.board = new int[ROWS][COLS];
        for (int r = 0; r < ROWS; r++) {
            for (int c = 0; c < COLS; c++) {
                float[] f = features(px, w, h, g.left(c), g.top(r), g.tileW, g.tileH);
                int best = UNKNOWN; float bd = Float.MAX_VALUE;
                if (f != null) {
                    for (int k = 0; k < CENTROIDS.length; k++) {
                        float d = 0;
                        for (int j = 0; j < f.length; j++) { float e = f[j] - CENTROIDS[k][j]; d += e * e; }
                        d = (float) Math.sqrt(d);
                        if (d < bd) { bd = d; best = k; }
                    }
                }
                if (bd > MAX_DIST) best = UNKNOWN;
                if (bd != Float.MAX_VALUE && bd > res.worstDist) res.worstDist = bd;
                res.board[r][c] = best;
                if (best == UNKNOWN) res.unknownCount++;
            }
        }
        return res;
    }
}
