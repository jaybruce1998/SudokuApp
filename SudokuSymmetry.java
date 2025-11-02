import java.util.ArrayList;
import java.util.Random;

public final class SudokuSymmetry {
	
	private static int rand(int m)
	{
		return (int)(Math.random()*m);
	}
	 
    public static void applyRandomSymmetry(int[][] values) {
        ArrayList<Integer> ops = new ArrayList<>(16);
        ops.add(0);               // transpose (at most once)
        ops.add(1); ops.add(1);   // bands: ≤2 generators
        ops.add(2); ops.add(2);   // stacks: ≤2 generators
        for (int i = 0; i < 6; i++) ops.add(3); // rows in bands: 2 per band (3 bands)
        for (int i = 0; i < 6; i++) ops.add(4); // cols in stacks: 2 per stack (3 stacks)

        for (int i = rand(17); i>0; i--) {
            switch (ops.remove(rand(ops.size()))) {
                case 0 -> transpose(values);
                case 1 -> randomBandOp(values);
                case 2 -> randomStackOp(values);
                case 3 -> randomRowsInBandOp(values);
                case 4 -> randomColsInStackOp(values);
            }
        }

        // Digits commute with grid ops; do 0..9 digit-swaps (1..9)
        for (int i = rand(9); i>0; i--) {
            int a=rand(9)+1, b=rand(9)+1;
			while(a==b)
				b=rand(9)+1;
            swapDigits(values, a, b);
        }
    }

    /** Transpose in-place (rows <-> columns) across main diagonal. */
    private static void transpose(int[][] a) {
        for (int r = 0; r < 9; r++) {
            for (int c = r + 1; c < 9; c++) {
                int t = a[r][c]; a[r][c] = a[c][r]; a[c][r] = t;
            }
        }
    }

    /** Swap two absolute rows r1, r2. */
    private static void swapRows(int[][] a, int r1, int r2) {
        if (r1 == r2) return;
        int[] t = a[r1]; a[r1] = a[r2]; a[r2] = t;
    }

    /** Swap two absolute columns c1, c2. */
    private static void swapCols(int[][] a, int c1, int c2) {
        if (c1 == c2) return;
        for (int r = 0; r < 9; r++) {
            int t = a[r][c1]; a[r][c1] = a[r][c2]; a[r][c2] = t;
        }
    }

    /** Swap two bands (row-blocks) b1, b2 in {0,1,2}. */
    private static void swapBands(int[][] a, int b1, int b2) {
        if (b1 == b2) return;
        for (int i = 0; i < 3; i++) swapRows(a, b1*3 + i, b2*3 + i);
    }

    /** Swap two stacks (column-blocks) s1, s2 in {0,1,2}. */
    private static void swapStacks(int[][] a, int s1, int s2) {
        if (s1 == s2) return;
        for (int r = 0; r < 9; r++) {
            for (int i = 0; i < 3; i++) {
                int c1 = s1*3 + i, c2 = s2*3 + i;
                int t = a[r][c1]; a[r][c1] = a[r][c2]; a[r][c2] = t;
            }
        }
    }

    /** Cycle rows within a given band: forward = (0->1->2->0), else inverse. */
    private static void cycleRowsInBand(int[][] a, int band, boolean forward) {
        int r0 = band*3, r1 = r0+1, r2 = r0+2;
        if (forward) { // [r0, r1, r2] -> [r2, r0, r1]
            int[] t = a[r2]; a[r2] = a[r1]; a[r1] = a[r0]; a[r0] = t;
        } else {       // [r0, r1, r2] -> [r1, r2, r0]
            int[] t = a[r0]; a[r0] = a[r1]; a[r1] = a[r2]; a[r2] = t;
        }
    }

    /** Cycle cols within a given stack: forward = (0->1->2->0), else inverse. */
    private static void cycleColsInStack(int[][] a, int stack, boolean forward) {
        int c0 = stack*3, c1 = c0+1, c2 = c0+2;
        for (int r = 0; r < 9; r++) {
            if (forward) { // [c0, c1, c2] -> [c2, c0, c1]
                int t = a[r][c2]; a[r][c2] = a[r][c1]; a[r][c1] = a[r][c0]; a[r][c0] = t;
            } else {       // [c0, c1, c2] -> [c1, c2, c0]
                int t = a[r][c0]; a[r][c0] = a[r][c1]; a[r][c1] = a[r][c2]; a[r][c2] = t;
            }
        }
    }

    /* ---------- Random S3 moves (grid families) ---------- */

    /** One random generator use in bands’ S3 (either a swap of two bands, or a 3-cycle). */
    private static void randomBandOp(int[][] a) {
        if (Math.random()<0.5) {
            // swap two distinct bands
            int b1=rand(3), b2=rand(3);
            while (b2 == b1)  b2=rand(3);
            swapBands(a, b1, b2);
        } else {
            // 3-cycle the bands (forward or inverse)
            if (Math.random()<0.5) {
                // (0 1 2) -> swap 0<->2 then swap 0<->1 (one of many realizations)
                swapBands(a, 0, 2); swapBands(a, 0, 1);
            } else {
                // (0 2 1) -> swap 0<->1 then swap 0<->2
                swapBands(a, 0, 1); swapBands(a, 0, 2);
            }
        }
    }

    /** One random generator use in stacks’ S3 (swap two stacks, or a 3-cycle). */
    private static void randomStackOp(int[][] a) {
        if (Math.random()<0.5) {
            int s1=rand(3), s2=rand(3);
            while (s2 == s1) s2=rand(3);
            swapStacks(a, s1, s2);
        } else {
            if (Math.random()<0.5) {
                swapStacks(a, 0, 2); swapStacks(a, 0, 1);
            } else {
                swapStacks(a, 0, 1); swapStacks(a, 0, 2);
            }
        }
    }

    /** One random generator use for rows within a random band (S3). */
    private static void randomRowsInBandOp(int[][] a) {
        int band = rand(3);
        if (Math.random()<0.5) {
            // swap two rows inside the chosen band
            int rA=rand(3), rB=rand(3);
            while (rB == rA) rB = rand(3);
            swapRows(a, band*3 + rA, band*3 + rB);
        } else {
            cycleRowsInBand(a, band, Math.random()<0.5);
        }
    }

    /** One random generator use for columns within a random stack (S3). */
    private static void randomColsInStackOp(int[][] a) {
        int stack = rand(3);
        if (Math.random()<0.5) {
            int cA=rand(3), cB=rand(3);
            while (cB == cA) cB=rand(3);
            swapCols(a, stack*3 + cA, stack*3 + cB);
        } else {
            cycleColsInStack(a, stack, Math.random()<0.5);
        }
    }

    private static void swapDigits(int[][] a, int d1, int d2) {
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                int v = a[r][c];
                if (v == d1) a[r][c] = d2;
                else if (v == d2) a[r][c] = d1;
            }
        }
    }
}
