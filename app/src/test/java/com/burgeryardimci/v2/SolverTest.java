package com.burgeryardimci.v2;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertTrue;

import java.util.List;
import org.junit.Test;

public class SolverTest {
    // D=dondurma(0) P=patates(1) I=içecek(2) B=burger(3)
    private static int[][] board(String... rows) {
        int[][] b = new int[rows.length][];
        for (int r = 0; r < rows.length; r++) {
            b[r] = new int[rows[r].length()];
            for (int c = 0; c < rows[r].length(); c++) b[r][c] = "DPIB".indexOf(rows[r].charAt(c));
        }
        return b;
    }

    private static final int[][] SAMPLE = board(
            "DPDBI", "PPIPI", "IIBPB", "DBBIB", "BBDPD", "IPBID", "PBDPI");

    @Test public void onceDortlu() {
        List<Solver.Move> m = Solver.rank(SAMPLE);
        assertTrue(m.get(0).label().startsWith("4"));
        assertTrue(m.get(1).label().startsWith("4"));
        assertEquals(5, m.get(0).r1 + 0); // 6. satır (0 tabanlı 5)
    }

    @Test public void besliYasakEnSonda() {
        List<Solver.Move> m = Solver.rank(SAMPLE);
        Solver.Move last = m.get(m.size() - 1);
        assertTrue(last.forbidden);
        for (int i = 0; i < m.size() - 1; i++) assertFalse(m.get(i).forbidden);
    }

    @Test public void kareDortluSayilir() {
        // (1,1)'deki dondurma ile alttaki burger yer değiştirince sol üstte 2x2 burger karesi oluşur
        int[][] b = board(
                "BBPDI", "BDIPD", "IBPIP", "PIDPI", "DPIDP", "PIDIP", "IDPDI");
        List<Solver.Move> m = Solver.rank(b);
        int kare = -1, ilkUclu = -1;
        for (int i = 0; i < m.size(); i++) {
            Solver.Move x = m.get(i);
            if (x.r1 == 1 && x.c1 == 1 && x.r2 == 2 && x.c2 == 1) kare = i;
            if (ilkUclu < 0 && x.label().startsWith("3")) ilkUclu = i;
        }
        assertTrue(kare >= 0);
        assertEquals("Kare", m.get(kare).label());
        assertTrue("kare 3'lülerden önce gelmeli", kare < ilkUclu);
    }
}
