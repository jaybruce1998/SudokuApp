import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.*;
import java.util.List;
import java.nio.file.Files;
import java.nio.file.Path;

public class SudokuApp {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame f = new JFrame("Sudoku");
            f.setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);
            f.setContentPane(new DifficultyPanel(f));
            f.pack();
            f.setLocationRelativeTo(null);
            f.setVisible(true);
        });
    }
}

// ---------------------------- Difficulty Screen ----------------------------
class DifficultyPanel extends JPanel {
	
	private static int[][][] SEVENTEEN = null;  // size 49158 x 9 x 9
	private static int[][][] NIGHTMARE = null;  // size 26365 x 9 x 9
	
    DifficultyPanel(JFrame frame) {
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(8, 12, 8, 12);

        JLabel title = new JLabel("Select Difficulty");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 22f));
        gbc.gridx = 0; gbc.gridy = 0; add(title, gbc);

        JPanel buttons = new JPanel(new GridLayout(3, 2, 10, 10));
        JButton easy = new JButton("Easy");
        JButton med  = new JButton("Medium");
        JButton hard = new JButton("Hard");
        JButton ext  = new JButton("Extreme");
		JButton b17 = new JButton("17");
		JButton nm = new JButton("Nightmare");
        buttons.add(easy); buttons.add(med); buttons.add(hard); buttons.add(ext); buttons.add(b17); buttons.add(nm);
        gbc.gridy = 1; add(buttons, gbc);

		JButton randomBtn = new JButton("Random");
		gbc.gridy = 2;
		add(randomBtn, gbc);

		JPanel importRow = new JPanel(new BorderLayout(8, 0));
		JTextField importField = new JTextField(); // no column hint
		importField.setPreferredSize(new Dimension(600, 25)); // fixed width

		JButton importBtn = new JButton("Import");
		importRow.add(importField, BorderLayout.CENTER);
		importRow.add(importBtn, BorderLayout.EAST);
		gbc.gridy = 3;
		gbc.fill = GridBagConstraints.HORIZONTAL;
		add(importRow, gbc);

        ActionListener start = e -> {
			String difficulty=((JButton)e.getSource()).getText();
			frame.setTitle("Sudoku - "+difficulty+" Puzzle");
            int depth = switch (difficulty) {
                case "Easy" -> 0; case "Medium" -> 1; case "Hard" -> 2; default -> 3;
            };
            Sudoku sudoku = new Sudoku(depth);
			System.out.println(sudoku);
			changeFrame(sudoku, difficulty);
        };
        easy.addActionListener(start);
        med.addActionListener(start);
        hard.addActionListener(start);
        ext.addActionListener(start);
		
		// "17" button -> lazy-load corpus, pick random grid, launch game
		b17.addActionListener(e -> {
			try {
				loadSeventeen();
				int[][] grid = SEVENTEEN[(int)(Math.random()*SEVENTEEN.length)];
				printGrid(grid);
				Sudoku s = new Sudoku(grid);
				String diff = s.difficulty();
				frame.setTitle("Sudoku - "+diff+" Puzzle");
				System.out.println(s);
				changeFrame(s, diff);
			} catch (Exception ex) {
				javax.swing.JOptionPane.showMessageDialog(
					this, "Failed to load 17.txt\n" + ex.getMessage(), "Error",
					javax.swing.JOptionPane.ERROR_MESSAGE
				);
			}
		});

		// "Nightmare" button -> lazy-load corpus, pick random grid, launch game
		nm.addActionListener(e -> {
			try {
				loadNightmare();
				int[][] grid = NIGHTMARE[(int)(Math.random()*NIGHTMARE.length)];
				printGrid(grid);
				Sudoku s = new Sudoku(grid);
				String diff = s.difficulty();
				frame.setTitle("Sudoku - "+diff+" Puzzle");
				System.out.println(s);
				changeFrame(s, diff);
			} catch (Exception ex) {
				javax.swing.JOptionPane.showMessageDialog(
					this, "Failed to load nightmare.txt\n" + ex.getMessage(), "Error",
					javax.swing.JOptionPane.ERROR_MESSAGE
				);
			}
		});
		
		randomBtn.addActionListener(e -> {
			frame.setTitle("Sudoku - Random Puzzle");
			Sudoku s = Sudoku.randomPuzzle();
			System.out.println(s);
			String diff = s.difficulty();
			changeFrame(s, diff);
		});

		importBtn.addActionListener(e -> {
			String text = importField.getText();
			if (text.isEmpty()) {
				JOptionPane.showMessageDialog(
					this,
					"Please paste an 81-character puzzle string.",
					"Import",
					JOptionPane.WARNING_MESSAGE
				);
				return;
			}
			try
			{
				Sudoku s = new Sudoku(text); // constructor defined elsewhere
				if (s.valid()) {
					String diff = s.difficulty();
					frame.setTitle("Sudoku - "+diff+" Puzzle");
					changeFrame(s, diff);
				}
				else
					JOptionPane.showMessageDialog(this, "Invalid puzzle string.", "Import", JOptionPane.ERROR_MESSAGE);
			}
			catch(IllegalArgumentException ex)
			{
				JOptionPane.showMessageDialog(this, ex.getMessage(), "Import", JOptionPane.ERROR_MESSAGE);
			}
		});
    }
	
	private static void printGrid(int[][] g)
	{
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				System.out.print(g[i][j]);
		System.out.println();
	}
	
	// Loads 17-clue set from "17.txt" once. Each line = 81 chars, '0' for blank.
	private static void loadSeventeen() throws Exception {
		if (SEVENTEEN != null) return;
		List<String> lines = Files.readAllLines(Path.of("17.txt"));
		SEVENTEEN = new int[49158][9][9];
		int idx = 0;
		for (String s : lines) {
			SEVENTEEN[idx++] = parse81(s);
		}
	}

	// Loads nightmare set from "nightmare.txt" once.
	private static void loadNightmare() throws Exception {
		if (NIGHTMARE != null) return;
		List<String> lines = Files.readAllLines(Path.of("nightmare.txt"));
		NIGHTMARE = new int[26365][9][9];
		int idx = 0;
		for (String s : lines) {
			NIGHTMARE[idx++] = parse81(s);
		}
	}

	// Parse an 81-char puzzle string into a 9x9 grid. Digits 1..9 kept, others => 0.
	private static int[][] parse81(String s) {
		int[][] g = new int[9][9];
		for (int r = 0, i=0; r < 9; r++) {
			for (int c = 0; c < 9; c++) {
				int v = s.charAt(i++) - '0';
				g[r][c] = (v > 0 && v < 10) ? v : 0;
			}
		}
		return g;
	}
	
	private void changeFrame(Sudoku sudoku, String difficulty)
	{
		JFrame f = (JFrame) SwingUtilities.getWindowAncestor(this);
		GamePanel game = new GamePanel(f, sudoku, difficulty, this);
		f.setContentPane(game);
		f.revalidate();
		f.pack();
		f.setLocationRelativeTo(null);
	}

    @Override public Dimension getPreferredSize() { return new Dimension(900, 260); }
}

// ---------------------------- Game Panel ----------------------------
class GamePanel extends JPanel {
    private final JFrame frame;
    private final Sudoku sudoku;
    private final DifficultyPanel backPanel;

    private final BoardPanel board;
    private final ControlPanel controls;

    private javax.swing.Timer timer;
    private long startMillis;
	
	private String difficulty;

    GamePanel(JFrame frame, Sudoku sudoku, String difficulty, DifficultyPanel backPanel) {
        this.frame = frame; this.sudoku = sudoku; this.backPanel = backPanel;
        setLayout(new BorderLayout());

        // Create board model from Sudoku
        BoardState init = BoardState.fromSudoku(sudoku);
        this.board = new BoardPanel(sudoku, init, this::onBoardChanged);
        this.controls = new ControlPanel(
                board,
                this::onUndo,
                this::onToggleMode,
                this::onToggleAuto,
                this::onToggleMistakes,
                this::onPickColor,
                this::onResetCandidates,
				board::resetCandidateColors,
				this::onToggleSingleColor
        );

        add(board, BorderLayout.CENTER);
        add(controls, BorderLayout.EAST);

		this.difficulty=difficulty;
        startTimer();
    }

    private void startTimer() {
        startMillis = System.currentTimeMillis();
        timer = new javax.swing.Timer(1000, e -> controls.setTimerText(elapsed()));
        timer.start();
    }

    private String elapsed() {
        long secs = (System.currentTimeMillis() - startMillis)/1000;
        long h = secs/3600, m = (secs%3600)/60, s = secs%60;
        return String.format("%02d:%02d:%02d", h, m, s);
    }

    private void onBoardChanged() {
        // Do NOT reset mistakes on undo: display cumulative mistakes instead of current grid errors
        controls.setMistakeCount(board.getMistakesTotal());
        if (board.isComplete()) {
            boolean ok = board.countMistakes() == 0; // current incorrect cells check remains
            if (!ok) {
                JOptionPane.showMessageDialog(this, "There are incorrectly filled cells.", difficulty, JOptionPane.WARNING_MESSAGE);
            } else {
                timer.stop();
                String msg = "Completed in " + elapsed() + " with " + board.getMistakesTotal() + " mistakes.";
                JOptionPane.showMessageDialog(this, msg, difficulty, JOptionPane.INFORMATION_MESSAGE);
                // Return to difficulty selection
				frame.setTitle("Sudoku");
                frame.setContentPane(backPanel);
                frame.revalidate();
                frame.pack();
                frame.setLocationRelativeTo(null);
            }
        }
    }

    private void onUndo() { board.undo(); }
    private void onToggleMode(BoardPanel.InputMode mode) { board.setMode(mode); }
    private void onToggleAuto(boolean b) { board.setAutoUpdate(b); }
    private void onToggleMistakes(boolean b) { board.setShowMistakes(b); }
	private void onToggleSingleColor(boolean b) { board.setSingleColorCells(b); }

    private void onPickColor(BoardPanel.CandColor c) { board.setSelectedColor(c); }
    private void onResetCandidates() { board.resetCandidates(); }

    @Override public Dimension getPreferredSize() { return new Dimension(980, 720); }
}


// ---------------------------- Board State ----------------------------
class BoardState {
    // fixed givens (from Sudoku.getValue)
    final boolean[][] given = new boolean[9][9];
    // current cell values (0 if empty)
    final int[][] values = new int[9][9];
    // candidates presence
    final boolean[][][] cand = new boolean[9][9][9];
    // candidate colors
    final byte[][][] candColor = new byte[9][9][9]; // 0=none, 1..6 = palette

    static BoardState fromSudoku(Sudoku s) {
        BoardState bs = new BoardState();
        for (int r=0;r<9;r++) for (int c=0;c<9;c++) {
            int v = s.getValue(r,c);
            bs.values[r][c] = v;
            bs.given[r][c] = v != 0;
            // initial candidates empty; users can populate; auto-update acts on existing candidates.
        }
        return bs;
    }

    BoardState deepCopy() {
        BoardState d = new BoardState();
        for (int r=0;r<9;r++) for (int c=0;c<9;c++) {
            d.given[r][c] = given[r][c];
            d.values[r][c] = values[r][c];
            for (int k=0;k<9;k++) { d.cand[r][c][k] = cand[r][c][k]; d.candColor[r][c][k] = candColor[r][c][k]; }
        }
        return d;
    }
}

// ---------------------------- Board Panel (Grid) ----------------------------
class BoardPanel extends JPanel {
    private int mistakesTotal = 0;

    private static final int CELL = 64; // cell size in pixels
    private static final int GRID_SIZE = CELL*9;

    enum InputMode { VALUE, TOGGLE, COLOR }
    enum CandColor { NONE, RED, ORANGE, YELLOW, GREEN, BLUE, VIOLET }

    private final Sudoku sudoku;
    private BoardState state;
    private final Deque<BoardState> undoStack = new ArrayDeque<>();
    private boolean autoUpdate = true;
    private boolean showMistakes = true;
	private boolean singleColorCells = true;

    private InputMode mode = InputMode.VALUE;
    private CandColor selectedColor = CandColor.RED;
    private Runnable changeListener;

    BoardPanel(Sudoku sudoku, BoardState initial, Runnable changeListener) {
        this.sudoku = sudoku; this.state = initial; this.changeListener = changeListener;
        setPreferredSize(new Dimension(GRID_SIZE+1, GRID_SIZE+1));
        setBackground(Color.WHITE);
        setFocusable(true);

        addMouseListener(new MouseAdapter() {
            @Override public void mousePressed(MouseEvent e) { handleClick(e.getX(), e.getY()); }
        });
    }

    // ---------------- Model control ----------------
    void setMode(InputMode m) { this.mode = m; }
    void setAutoUpdate(boolean b) { this.autoUpdate = b; repaint(); }
    void setShowMistakes(boolean b) { this.showMistakes = b; repaint(); }
	void setSingleColorCells(boolean b) { this.singleColorCells = b; }
    void setSelectedColor(CandColor c) { this.selectedColor = c; }

    void undo() {
        if (!undoStack.isEmpty()) {
            state = undoStack.pop();
            // mistakesTotal is intentionally NOT modified here (requirement #1)
            repaint();
            if (changeListener != null) changeListener.run();
        }
    }

    int countMistakes() {
        int m=0;
        for (int r=0;r<9;r++) for (int c=0;c<9;c++) {
            int v = state.values[r][c];
            if (v!=0 && !state.given[r][c] && !sudoku.isCorrect(r,c,v)) m++;
        }
        return m;
    }

    int getMistakesTotal()
	{
		return mistakesTotal;
	}

    boolean isComplete() {
        for (int r=0;r<9;r++) for (int c=0;c<9;c++) if (state.values[r][c]==0) return false;
        return true;
    }

    private void pushUndo() { undoStack.push(state.deepCopy()); }

    private void setValue(int r, int c, int v) {
        if (state.given[r][c]) return;
        pushUndo();
        state.values[r][c] = v;
        // clear candidates in the cell
        for (int k=0;k<9;k++){ state.cand[r][c][k]=false; state.candColor[r][c][k]=0; }
        if (v!=0 && !sudoku.isCorrect(r,c,v)) {
            // increment cumulative mistakes on incorrect entry (requirement #1)
            mistakesTotal++;
        }
        if (autoUpdate && v!=0) removePeersCandidates(r,c,v);
        repaint();
        if (changeListener!=null) changeListener.run();
    }

    private void removePeersCandidates(int r, int c, int v) {
        int d = v-1;
        // row
        for (int cc=0; cc<9; cc++) { if (cc!=c) clearCand(r,cc,d); }
        // col
        for (int rr=0; rr<9; rr++) { if (rr!=r) clearCand(rr,c,d); }
        // box
        int br = (r/3)*3, bc=(c/3)*3;
        for (int rr=br; rr<br+3; rr++) for (int cc=bc; cc<bc+3; cc++) if (!(rr==r && cc==c)) clearCand(rr,cc,d);
    }

    private void clearCand(int r, int c, int d) {
        state.cand[r][c][d] = false; state.candColor[r][c][d]=0;
    }

    private void toggleCandidate(int r, int c, int d) {
        if (state.given[r][c] || state.values[r][c]!=0) return;
        pushUndo();
        state.cand[r][c][d] = !state.cand[r][c][d];
        if (!state.cand[r][c][d]) state.candColor[r][c][d]=0;
        repaint();
        if (changeListener!=null) changeListener.run();
    }

	private void setCandidateColored(int r, int c, int d) {
		if (state.given[r][c] || state.values[r][c] != 0) return;
		pushUndo();

		// Always keep the candidate present
		state.cand[r][c][d] = true;

		byte current = state.candColor[r][c][d];
		byte wanted  = (byte) selectedColor.ordinal();

		if (current == wanted && current != 0) {
			// same color -> remove just the background color
			state.candColor[r][c][d] = 0;
		} else {
			if(singleColorCells)
				for(int k=0; k<9; k++)
					if(state.candColor[r][c][k]!=wanted)
						state.candColor[r][c][k] = 0;
			state.candColor[r][c][d] = wanted;
		}

		repaint();
		if (changeListener != null) changeListener.run();
	}

	private void handleClick(int x, int y) {
		if (x < 0 || y < 0 || x > GRID_SIZE || y > GRID_SIZE) return;
		int c = x / CELL; int r = y / CELL;
		if (r < 0 || r >= 9 || c < 0 || c >= 9) return;
		if (state.given[r][c]) return;

		// Requirement #3: clicking a user-filled cell removes its value (any mode)
		if (state.values[r][c] != 0) {
			pushUndo();
			state.values[r][c] = 0;
			// special case: after delete, cell has NO candidates
			for (int k = 0; k < 9; k++) { state.cand[r][c][k] = false; state.candColor[r][c][k] = 0; }
			repaint();
			if (changeListener != null) changeListener.run();
			return;
		}

		// Within-cell subregion for candidate grid (3x3 layout)
		int lx = x - c * CELL; int ly = y - r * CELL; // local coords in cell
		int subW = CELL / 3; int subH = CELL / 3;
		int sc = Math.min(lx / subW, 2); // 0..2
		int sr = Math.min(ly / subH, 2); // 0..2
		int d = sr * 3 + sc; // 0..8 (candidate index for 1..9)

		boolean hasCandidate = state.cand[r][c][d];

		switch (mode) {
			case VALUE: {
				if (hasCandidate) {
					setValue(r, c, d + 1);
				} else {
					// add candidate first
					toggleCandidate(r, c, d);
				}
				break;
			}
			case TOGGLE: {
				toggleCandidate(r, c, d);
				break;
			}
			case COLOR: {
				setCandidateColored(r, c, d);
				break;
			}
		}
	}

    // ---------------- Painting ----------------
    @Override protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // cells background
        g2.setColor(Color.WHITE);
        g2.fillRect(0,0,GRID_SIZE,GRID_SIZE);

        // draw candidates backgrounds (color squares in 3x3 mini-grid)
        for (int r=0;r<9;r++) for (int c=0;c<9;c++) {
            if (state.values[r][c]!=0) continue;
            for (int k=0;k<9;k++) if (state.cand[r][c][k]) {
                int sr = k/3, sc = k%3;
                int x = c*CELL + sc*(CELL/3);
                int y = r*CELL + sr*(CELL/3);
                Color col = paletteColor(state.candColor[r][c][k]);
                if (col != null) {
                    g2.setColor(col);
                    g2.fillRect(x+2, y+2, CELL/3-4, CELL/3-4);
                }
            }
        }

        // draw values or candidate digits
        Font valueFont = getFont().deriveFont(Font.BOLD, CELL*0.6f);
        Font candFont = getFont().deriveFont(Font.PLAIN, CELL*0.22f);

        for (int r=0;r<9;r++) for (int c=0;c<9;c++) {
            int x0 = c*CELL, y0 = r*CELL;
            int v = state.values[r][c];
            if (v!=0) {
                // value
                g2.setFont(valueFont);
                if (state.given[r][c]) {
                    g2.setColor(Color.BLACK);
                } else if (showMistakes && !sudoku.isCorrect(r,c,v)) {
                    g2.setColor(new Color(200,0,0));
                } else {
                    g2.setColor(new Color(0,70,200));
                }
                String s = Integer.toString(v);
                FontMetrics fm = g2.getFontMetrics();
                int tx = x0 + (CELL - fm.stringWidth(s)) / 2;
                int ty = y0 + (CELL + fm.getAscent() - fm.getDescent()) / 2;
                g2.drawString(s, tx, ty);
            } else {
                // candidates
                g2.setFont(candFont);
                g2.setColor(Color.DARK_GRAY);
                for (int k=0;k<9;k++) if (state.cand[r][c][k]) {
                    int sr = k/3, sc = k%3;
                    String s = Integer.toString(k+1);
                    FontMetrics fm = g2.getFontMetrics();
                    int cx = x0 + sc*(CELL/3) + (CELL/3 - fm.stringWidth(s))/2;
                    int cy = y0 + sr*(CELL/3) + (CELL/3 + fm.getAscent() - fm.getDescent())/2;
                    g2.drawString(s, cx, cy);
                }
            }
        }

        // grid lines
        for (int i=0;i<=9;i++) {
            g2.setColor(i%3==0? Color.BLACK : new Color(180,180,180));
            int w = (i%3==0? 3:1);
            // vertical
            g2.fillRect(i*CELL - w/2, 0, w, GRID_SIZE);
            // horizontal
            g2.fillRect(0, i*CELL - w/2, GRID_SIZE, w);
        }

        // border
        g2.setColor(Color.BLACK);
        g2.drawRect(0,0,GRID_SIZE,GRID_SIZE);
    }

    // Reset candidates button handler (requirement #2)
    void resetCandidates() {
        pushUndo();
        for (int r=0;r<9;r++) for (int c=0;c<9;c++) {
            if (state.values[r][c] != 0) continue; // skip filled cells
            for (int k=0;k<9;k++) { state.cand[r][c][k] = false; state.candColor[r][c][k]=0; }
            if (!autoUpdate) {
                for (int k=0;k<9;k++) state.cand[r][c][k] = true; // all 1..9
            } else {
                for (int k=0;k<9;k++) {
                    int v = k+1;
                    if (!conflicts(r,c,v)) state.cand[r][c][k] = true;
                }
            }
        }
        repaint();
        if (changeListener!=null) changeListener.run();
    }
	
	void resetCandidateColors() {
		pushUndo();
		for (int r = 0; r < 9; r++) {
			for (int c = 0; c < 9; c++) {
				for (int k = 0; k < 9; k++) {
					state.candColor[r][c][k] = 0; // strip color only
				}
			}
		}
		repaint();
		if (changeListener != null) changeListener.run();
	}

    private boolean conflicts(int r, int c, int v) {
        // row/col
        for (int cc=0; cc<9; cc++) if (state.values[r][cc]==v) return true;
        for (int rr=0; rr<9; rr++) if (state.values[rr][c]==v) return true;
        // box
        int br=(r/3)*3, bc=(c/3)*3;
        for (int rr=br; rr<br+3; rr++) for (int cc=bc; cc<bc+3; cc++) if (state.values[rr][cc]==v) return true;
        return false;
    }

    private Color paletteColor(byte idx) {
        return switch (idx) {
            case 1 -> new Color(235, 64, 52);       // RED
            case 2 -> new Color(245, 150, 39);      // ORANGE
            case 3 -> new Color(255, 218, 68);      // YELLOW
            case 4 -> new Color(80, 200, 120);      // GREEN
            case 5 -> new Color(66, 135, 245);      // BLUE
            case 6 -> new Color(148, 87, 235);      // VIOLET
            default -> null;
        };
    }
}

// ---------------------------- Controls (Sidebar) ----------------------------
class ControlPanel extends JPanel {
    private final JLabel timerLabel = new JLabel("00:00:00");
    private final JLabel mistakesLabel = new JLabel("Mistakes: 0");

    private final BoardPanel board;     // keep for label updates
    private boolean showMistakesUI = true; // tracks current checkbox state
	private JRadioButton colorRadio; // candidate color radio
	
	
    ControlPanel(BoardPanel board,
                 Runnable undoAction,
                 java.util.function.Consumer<BoardPanel.InputMode> setMode,
                 java.util.function.Consumer<Boolean> setAuto,
                 java.util.function.Consumer<Boolean> setMistakes,
                 java.util.function.Consumer<BoardPanel.CandColor> setColor,
                 Runnable resetCandidatesAction,
				 Runnable resetColorsAction,
				 java.util.function.Consumer<Boolean> setSingleColorCells)
	{
		this.board=board;
        setPreferredSize(new Dimension(300, 720));
        setLayout(new GridBagLayout());
        GridBagConstraints gbc = new GridBagConstraints();
        gbc.insets = new Insets(6,8,6,8);
        gbc.gridx=0; gbc.weightx=1; gbc.fill=GridBagConstraints.HORIZONTAL;

        JLabel title = new JLabel("Options");
        title.setFont(title.getFont().deriveFont(Font.BOLD, 18f));
        gbc.gridy=0; add(title, gbc);

        // Timer & mistakes
        JPanel timeBox = new JPanel(new GridLayout(2,1));
        timerLabel.setFont(timerLabel.getFont().deriveFont(Font.BOLD, 20f));
        timeBox.add(timerLabel);
        timeBox.add(mistakesLabel);
        gbc.gridy++; add(timeBox, gbc);

        // Checkboxes
        JCheckBox auto = new JCheckBox("Auto-update clues", true);
        JCheckBox showM = new JCheckBox("Show mistakes", true);
        auto.addActionListener(e -> setAuto.accept(auto.isSelected()));
		showM.addActionListener(e -> {
			boolean on = showM.isSelected();
			showMistakesUI = on;
			setMistakes.accept(on);             // notify BoardPanel
			if (on) {
				// show the live number again
				setMistakeCount(board.getMistakesTotal());
			} else {
				// hide as '?'
				mistakesLabel.setText("Mistakes: ?");
			}
		});
        gbc.gridy++; add(auto, gbc);
        gbc.gridy++; add(showM, gbc);
		JCheckBox singleColor = new JCheckBox("Single color cells", true);
		singleColor.addActionListener(e -> setSingleColorCells.accept(singleColor.isSelected()));
		gbc.gridy++; add(singleColor, gbc);

        // Input mode
        JLabel modeLbl = new JLabel("Input Mode:");
        gbc.gridy++; add(modeLbl, gbc);
        ButtonGroup bg = new ButtonGroup();
        JRadioButton mValue = new JRadioButton("Value", true);
        JRadioButton mToggle = new JRadioButton("Candidate toggle");
        JRadioButton mColor = new JRadioButton("Candidate color");
		this.colorRadio = mColor;
        bg.add(mValue); bg.add(mToggle); bg.add(mColor);
        mValue.addActionListener(e -> setMode.accept(BoardPanel.InputMode.VALUE));
        mToggle.addActionListener(e -> setMode.accept(BoardPanel.InputMode.TOGGLE));
        mColor.addActionListener(e -> setMode.accept(BoardPanel.InputMode.COLOR));
        gbc.gridy++; add(mValue, gbc);
        gbc.gridy++; add(mToggle, gbc);
        gbc.gridy++; add(mColor, gbc);

        // Color palette (3x2 grid)
        JLabel palLbl = new JLabel("Candidate Colors:");
        gbc.gridy++; add(palLbl, gbc);
        JPanel palette = new JPanel(new GridLayout(3,2,6,6));
        addColorButton(palette, new Color(235,64,52), "RED", BoardPanel.CandColor.RED, setColor, setMode);
        addColorButton(palette, new Color(245,150,39), "ORANGE", BoardPanel.CandColor.ORANGE, setColor, setMode);
        addColorButton(palette, new Color(255,218,68), "YELLOW", BoardPanel.CandColor.YELLOW, setColor, setMode);
        addColorButton(palette, new Color(80,200,120), "GREEN", BoardPanel.CandColor.GREEN, setColor, setMode);
        addColorButton(palette, new Color(66,135,245), "BLUE", BoardPanel.CandColor.BLUE, setColor, setMode);
        addColorButton(palette, new Color(148,87,235), "VIOLET", BoardPanel.CandColor.VIOLET, setColor, setMode);
        gbc.gridy++; add(palette, gbc);

        JButton reset = new JButton("Reset candidates");
        reset.addActionListener(e -> resetCandidatesAction.run());
        gbc.gridy++; add(reset, gbc);
		
		JButton resetColors = new JButton("Reset colors");
		resetColors.addActionListener(e -> resetColorsAction.run());
		gbc.gridy++; add(resetColors, gbc);

        // Undo button
        JButton undo = new JButton("Undo");
        undo.addActionListener(e -> undoAction.run());
        gbc.gridy++; add(undo, gbc);

        gbc.weighty = 1; gbc.gridy++; add(Box.createVerticalGlue(), gbc);
    }

    private void addColorButton(JPanel p, Color color, String tooltip, BoardPanel.CandColor id,
                                java.util.function.Consumer<BoardPanel.CandColor> setColor,
								java.util.function.Consumer<BoardPanel.InputMode> setMode) {
        JButton b = new JButton();
        b.setBackground(color);
        b.setOpaque(true);
        b.setBorder(BorderFactory.createLineBorder(Color.DARK_GRAY));
        b.setPreferredSize(new Dimension(40, 32));
        b.setToolTipText(tooltip);
		b.addActionListener(e -> {
			// one click does everything
			if (colorRadio != null) colorRadio.setSelected(true);
			setMode.accept(BoardPanel.InputMode.COLOR);
			setColor.accept(id);
		});
        p.add(b);
    }

    void setTimerText(String t) { timerLabel.setText(t); }
	void setMistakeCount(int n) {
		if (showMistakesUI) {
			mistakesLabel.setText("Mistakes: " + n);
		} else {
			mistakesLabel.setText("Mistakes: ?");
		}
	}

}