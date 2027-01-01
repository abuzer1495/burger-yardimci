package com.burgeryardimci.v2;

import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

/**
 * Teoman'ın kuralları:
 *  1) 4'lü (yatay/dikey 4 ya da 2x2 kare) yapan hamle önce gelir.
 *  2) 4'lü yoksa en çok taş patlatan 3'lü (zincirleme düşüşler dahil).
 *  3) 5'li ve üstü yasak: hiçbir adımda (zincir dahil) 5 ve daha büyük grup oluşmamalı.
 * Yukarıdan gelecek yeni taşlar bilinmez, boş sayılır.
 */
public final class Solver {
    static final int R = Recognizer.ROWS, C = Recognizer.COLS, E = -1;

    public static final class Move {
        public int r1, c1, r2, c2;
        public int firstSize;      // ilk patlayan en büyük grup
        public boolean firstIsSquare;
        public int fours;          // zincir dahil 4'lü sayısı
        public int cleared;        // zincir dahil patlayan taş
        public int cascades;
        public int futureFours;    // sonrasında görünen taşlarla kalan 4'lü hamle sayısı
        public boolean forbidden;
        public Set<Integer> firstCells = new HashSet<>();
        public String label() {
            if (forbidden) return "5'li (yasak)";
            String base = firstSize == 4 ? (firstIsSquare ? "Kare" : "4'lü") : "3'lü";
            if (cascades > 0) base += " +" + cascades + " zincir";
            return base;
        }
        boolean isFour() { return !forbidden && firstSize == 4; }
    }

    static final class Step { int maxSize; int fours; int cleared; boolean square; Set<Integer> cells; }

    /** Bir adım: grupları bul, temizle, düşür. Eşleşme yoksa null. */
    static Step step(int[][] g) {
        List<Set<Integer>> found = new ArrayList<>();
        List<Boolean> isSq = new ArrayList<>();
        for (int r = 0; r < R; r++) {
            int c = 0;
            while (c < C) {
                int e = c;
                while (e + 1 < C && g[r][c] != E && g[r][e + 1] == g[r][c]) e++;
                if (g[r][c] != E && e - c + 1 >= 3) {
                    Set<Integer> s = new HashSet<>();
                    for (int i = c; i <= e; i++) s.add(r * C + i);
                    found.add(s); isSq.add(false);
                }
                c = e + 1;
            }
        }
        for (int c = 0; c < C; c++) {
            int r = 0;
            while (r < R) {
                int e = r;
                while (e + 1 < R && g[r][c] != E && g[e + 1][c] == g[r][c]) e++;
                if (g[r][c] != E && e - r + 1 >= 3) {
                    Set<Integer> s = new HashSet<>();
                    for (int i = r; i <= e; i++) s.add(i * C + c);
                    found.add(s); isSq.add(false);
                }
                r = e + 1;
            }
        }
        for (int r = 0; r + 1 < R; r++) for (int c = 0; c + 1 < C; c++) {
            int v = g[r][c];
            if (v != E && g[r][c + 1] == v && g[r + 1][c] == v && g[r + 1][c + 1] == v) {
                Set<Integer> s = new HashSet<>();
                s.add(r * C + c); s.add(r * C + c + 1); s.add((r + 1) * C + c); s.add((r + 1) * C + c + 1);
                found.add(s); isSq.add(true);
            }
        }
        if (found.isEmpty()) return null;
        // örtüşen grupları birleştir
        List<Set<Integer>> merged = new ArrayList<>();
        List<Boolean> mSq = new ArrayList<>();
        for (int i = 0; i < found.size(); i++) {
            Set<Integer> s = new HashSet<>(found.get(i));
            boolean sq = isSq.get(i);
            for (int j = merged.size() - 1; j >= 0; j--) {
                Set<Integer> m = merged.get(j);
                boolean overlap = false;
                for (Integer x : s) if (m.contains(x)) { overlap = true; break; }
                if (overlap) { s.addAll(m); sq |= mSq.get(j); merged.remove(j); mSq.remove(j); }
            }
            merged.add(s); mSq.add(sq);
        }
        Step st = new Step();
        st.cells = new HashSet<>();
        for (int i = 0; i < merged.size(); i++) {
            Set<Integer> m = merged.get(i);
            st.cells.addAll(m);
            if (m.size() > st.maxSize) { st.maxSize = m.size(); st.square = mSq.get(i) && m.size() == 4; }
            if (m.size() == 4) st.fours++;
        }
        st.cleared = st.cells.size();
        for (Integer k : st.cells) g[k / C][k % C] = E;
        for (int c = 0; c < C; c++) {
            int w = R - 1;
            for (int r = R - 1; r >= 0; r--) if (g[r][c] != E) { int v = g[r][c]; g[r][c] = E; g[w--][c] = v; }
        }
        return st;
    }

    static int[][] copy(int[][] b) {
        int[][] g = new int[R][];
        for (int r = 0; r < R; r++) g[r] = b[r].clone();
        return g;
    }

    /** Hamleyi uygula ve zinciri sonuna kadar çalıştır. Geçersizse null. */
    static Move simulate(int[][] board, int r1, int c1, int r2, int c2, int[][] out) {
        int[][] g = out;
        for (int r = 0; r < R; r++) System.arraycopy(board[r], 0, g[r], 0, C);
        int t = g[r1][c1]; g[r1][c1] = g[r2][c2]; g[r2][c2] = t;
        Step s = step(g);
        if (s == null) return null;
        Move m = new Move();
        m.r1 = r1; m.c1 = c1; m.r2 = r2; m.c2 = c2;
        m.firstSize = s.maxSize; m.firstIsSquare = s.square; m.firstCells = s.cells;
        m.fours = s.fours; m.cleared = s.cleared;
        m.forbidden = s.maxSize >= 5;
        while (true) {
            Step n = step(g);
            if (n == null) break;
            m.cascades++; m.cleared += n.cleared; m.fours += n.fours;
            if (n.maxSize >= 5) m.forbidden = true;
        }
        return m;
    }

    static List<int[]> swaps(int[][] b) {
        List<int[]> out = new ArrayList<>();
        for (int r = 0; r < R; r++) for (int c = 0; c < C; c++) {
            if (b[r][c] == E) continue;
            if (c + 1 < C && b[r][c + 1] != E && b[r][c + 1] != b[r][c]) out.add(new int[]{r, c, r, c + 1});
            if (r + 1 < R && b[r + 1][c] != E && b[r + 1][c] != b[r][c]) out.add(new int[]{r, c, r + 1, c});
        }
        return out;
    }

    static int countFourMoves(int[][] b) {
        int n = 0; int[][] tmp = new int[R][C];
        for (int[] s : swaps(b)) {
            Move m = simulate(b, s[0], s[1], s[2], s[3], tmp);
            if (m != null && m.isFour()) n++;
        }
        return n;
    }

    /** Tüm hamleler, en iyiden kötüye. Yasaklar en sonda. */
    public static List<Move> rank(int[][] board) {
        List<Move> all = new ArrayList<>();
        int[][] tmp = new int[R][C];
        for (int[] s : swaps(board)) {
            Move m = simulate(board, s[0], s[1], s[2], s[3], tmp);
            if (m == null) continue;
            if (!m.forbidden) m.futureFours = countFourMoves(tmp);
            all.add(m);
        }
        Collections.sort(all, new Comparator<Move>() {
            @Override public int compare(Move a, Move b) {
                if (a.forbidden != b.forbidden) return a.forbidden ? 1 : -1;
                if (a.isFour() != b.isFour()) return a.isFour() ? -1 : 1;
                if (a.fours != b.fours) return b.fours - a.fours;
                if (a.cleared != b.cleared) return b.cleared - a.cleared;
                if (a.futureFours != b.futureFours) return b.futureFours - a.futureFours;
                return Math.max(b.r1, b.r2) - Math.max(a.r1, a.r2); // eşitse alttaki
            }
        });
        return all;
    }
}
