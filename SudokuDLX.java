import java.util.ArrayDeque;

public final class SudokuDLX {

    // ----- Exact-cover column mapping (0..323) -----
    //  0..80   : each cell (r,c) must be filled once
    // 81..161  : each row r has digit d once
    // 162..242 : each col c has digit d once
    // 243..323 : each box b has digit d once
    private static int cellCol(int r, int c)       { return r * 9 + c; }               // 0..80
    private static int rowDigCol(int r, int d)     { return 81 + r * 9 + d; }          // 81..161
    private static int colDigCol(int c, int d)     { return 162 + c * 9 + d; }         // 162..242
    private static int boxIndex(int r, int c)      { return (r / 3) * 3 + (c / 3); }   // 0..8
    private static int boxDigCol(int b, int d)     { return 243 + b * 9 + d; }         // 243..323
    private static int rowId(int r, int c, int d)  { return (r * 9 + c) * 9 + d; }     // 0..728

    // ----- DLX structures -----
    private static class Node {
        Node L, R, U, D;
        Column C;
        int rid; // candidate row-id for solution reconstruction
        Node() { L = R = U = D = this; }
    }
    private static final class Column extends Node {
        int size;  // number of nodes currently in this column
        int name;  // column id
        Column(int name) { super(); this.name = name; }
    }

    private static final class DLX {
        final Column header;
        final Column[] cols;
        // Solution stack (we only need count, but keeping rIds helps when applying givens)
        int solutionsFound;
        int limit;
		int[][] solution;
		final ArrayDeque<Node> choiceStack = new ArrayDeque<>();

        DLX(int ncols) {
            header = new Column(-1);
            cols = new Column[ncols];
            Column last = header;
            // link column headers left-right in a circle
            for (int i = 0; i < ncols; i++) {
                Column c = new Column(i);
                cols[i] = c;
                // insert c to the right of 'last'
                c.R = last.R; c.L = last;
                last.R.L = c; last.R = c;
                last = c;
            }
        }

        void appendRow(int rid, int[] colIds) {
            Node first = null, prev = null;
            for (int cid : colIds) {
                Column col = cols[cid];
                Node node = new Node();
                node.C = col;
                node.rid = rid;

                // insert node at bottom of column (above header)
                node.D = col;
                node.U = col.U;
                col.U.D = node;
                col.U = node;
                col.size++;

                // horizontal circular links within the row
                if (first == null) {
                    first = node;
                    node.L = node.R = node;
                } else {
                    node.L = prev;
                    node.R = prev.R;
                    prev.R.L = node;
                    prev.R = node;
                }
                prev = node;
            }
        }

        // Knuth cover/uncover
        void cover(Column c) {
            c.R.L = c.L; c.L.R = c.R;
            for (Node i = c.D; i != c; i = i.D) {
                for (Node j = i.R; j != i; j = j.R) {
                    j.D.U = j.U;
                    j.U.D = j.D;
                    j.C.size--;
                }
            }
        }
        void uncover(Column c) {
            for (Node i = c.U; i != c; i = i.U) {
                for (Node j = i.L; j != i; j = j.L) {
                    j.C.size++;
                    j.D.U = j;
                    j.U.D = j;
                }
            }
            c.R.L = c; c.L.R = c;
        }

        Column chooseColumn() {
            Column best = null;
            int bestSize = Integer.MAX_VALUE;
            for (Column c = (Column)header.R; c != header; c = (Column) c.R) {
                if (c.size < bestSize) {
                    bestSize = c.size;
                    best = c;
                    if (bestSize <= 1) break; // MRV heuristic
                }
            }
            return best;
        }

        void search() {
            if (solutionsFound >= limit) return;
            if (header.R == header) { // all columns covered -> solution
                if(++solutionsFound==1)
				{
					solution=new int[9][9];
					for (Node n : choiceStack) {
						int rid = n.rid; // (r*9 + c)*9 + d
						int rc  = rid / 9;
						int r   = rc / 9;
						int c   = rc % 9;
						int d   = rid % 9;
						solution[r][c] = d + 1;
					}
				}
                return;
            }
            Column c = chooseColumn();
            if (c.size == 0) return; // dead end
            cover(c);
            for (Node r = c.D; r != c; r = r.D) {
                // choose row r: cover its other columns
				choiceStack.push(r);
                for (Node j = r.R; j != r; j = j.R) cover(j.C);

                search();

                // backtrack
                for (Node j = r.L; j != r; j = j.L) uncover(j.C);
				choiceStack.pop();
                if (solutionsFound >= limit) { uncover(c); return; }
            }
            uncover(c);
        }
    }

    // Build a fresh DLX for Sudoku (729 rows x 324 columns in sparse form)
    private static DLX buildSudokuDLX() {
        DLX dlx = new DLX(324);
        // For each (r,c,d) add a row with 4 ones
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                for (int d = 0; d < 9; d++) {
                    int[] cols = new int[] {
                        cellCol(r, c),
                        rowDigCol(r, d),
                        colDigCol(c, d),
                        boxDigCol(boxIndex(r, c), d)
                    };
                    dlx.appendRow(rowId(r,c,d), cols);
                }
            }
        }
        return dlx;
    }

    // Locate the row-node corresponding to the given (r,c,d) and cover its columns (i.e., apply a clue)
    private static void applyGiven(DLX dlx, int r, int c, int d) {
        // r,c,d are 0-based here; d in 0..8
        Column cellCol = dlx.cols[cellCol(r, c)];
        Node n = cellCol.D;
        Node target = null;
        while (n != cellCol) {
            // Walk across the row to see if it contains the row-digit column for (r,d)
            boolean ok = false;
            Node j = n;
            do {
                int name = j.C.name;
                if (name >= 81 && name < 162) { // row-digit
                    int rd = name - 81;
                    int rr = rd / 9;
                    int dd = rd % 9;
                    if (rr == r && dd == d) { ok = true; break; }
                }
                j = j.R;
            } while (j != n);
            if (ok) { target = n; break; }
            n = n.D;
        }
        if (target == null) throw new IllegalArgumentException("r"+(r+1)+"c"+(c+1)+"="+(d+1)+" is impossible.");

        // Cover the four columns of this chosen row (same as selecting it in search)
        dlx.cover(target.C);
        for (Node j = target.R; j != target; j = j.R) dlx.cover(j.C);
    }

    public static int[][] solution(int[][] g) {

        DLX dlx = buildSudokuDLX();

        // Apply givens
        for (int r = 0; r < 9; r++) {
            for (int c = 0; c < 9; c++) {
                int val = g[r][c];
                if (val == 0) continue;
                // translate to 0-based digit
                applyGiven(dlx, r, c, val - 1);
            }
        }

        // Count up to 2 solutions
        dlx.limit = 2;
        dlx.solutionsFound = 0;
        dlx.search();
        return dlx.solutionsFound == 1?dlx.solution:null;
    }
	
	public static boolean legal(int[][] g)
	{
		return solution(g)!=null;
	}
}
