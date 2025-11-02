import java.util.ArrayList;

public class Sudoku
{
	private class Cell
	{
		int r, c;
		public Cell(int r, int c)
		{
			this.r=r;
			this.c=c;
		}
		public String toString()
		{
			return "["+r+","+c+"]";
		}
	}
	
	private static class GridBits
	{
		private int first;
		private long last;
		public void set(int bit)
		{
			if(bit<17)
				first|=(1<<bit);          // first holds bits 0..16
			else
				last|=(1L<<(bit - 17)); // last holds bits 17..80 (64 bits)
		}
		public boolean get(int bit)
		{
			return ((bit<17?first>>bit:last>>(bit-17))&1)!=0;
		}
		public boolean legal(GridBits g)
		{
			return ((first&g.first)|(last&g.last))==0L;
		}
	}

	private static GridBits[] buildPerms() {
		GridBits[] packed = new GridBits[46656];
		int[][][] TRIPLES = new int[216][3][3];
		int[][] S3 = {
			{0, 1, 2}, {0, 2, 1}, {1, 0, 2},
			{1, 2, 0}, {2, 0, 1}, {2, 1, 0}
		};
		int[][] ROW_MAP = new int[216][9];
		int[][] COL_MAP = new int[216][9];

		int idx = 0;
		for (int a = 0; a < 6; a++)
			for (int b = 0; b < 6; b++)
				for (int c = 0; c < 6; c++) {
					TRIPLES[idx][0][0] = S3[a][0]; TRIPLES[idx][0][1] = S3[a][1]; TRIPLES[idx][0][2] = S3[a][2];
					TRIPLES[idx][1][0] = S3[b][0]; TRIPLES[idx][1][1] = S3[b][1]; TRIPLES[idx][1][2] = S3[b][2];
					TRIPLES[idx][2][0] = S3[c][0]; TRIPLES[idx][2][1] = S3[c][1]; TRIPLES[idx][2][2] = S3[c][2];
					for (int band = 0; band < 3; band++)
						for (int i = 0; i < 3; i++) {
							int src = 3 * band + i;
							int dst = 3 * band + TRIPLES[idx][band][i];
							ROW_MAP[idx][dst] = (src % 3) * 3 + (src / 3);
							COL_MAP[idx][src] = dst;
						}
					idx++;
				}

		idx = 0;
		for (int rb = 0; rb < 216; rb++) {
			for (int cb = 0; cb < 216; cb++) {
				GridBits gb = new GridBits(); // first=0, last=0 by default
				for (int r = 0; r < 9; r++) {
					int cBase  = ROW_MAP[rb][r];
					int cFinal = COL_MAP[cb][cBase];
					int bit = r * 9 + cFinal; // 0..80
					gb.set(bit);
				}
				packed[idx++] = gb;
			}
		}
		return packed;
	}

	private static final GridBits[] PERMS=buildPerms();
	
	private ArrayList<Integer> ind;
	private boolean[][][] candidates;
	private int[][] complete, values, remaining, rRemaining, cRemaining, bRemaining;
	private boolean solvable;
	
	public Sudoku()
	{
		candidates=new boolean[9][9][9];
		values=new int[9][9];
		remaining=new int[9][9];
		rRemaining=new int[9][9];
		cRemaining=new int[9][9];
		bRemaining=new int[9][9];
	}
	
	public boolean valid()
	{
		return complete!=null;
	}
	
	private static int rand(int m)
	{
		return (int)(Math.random()*m);
	}
	
	private void randomize(boolean[][] filled)
	{
		ArrayList<Cell> l=new ArrayList<>();
		fill(l);
		Cell c;
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				values[i][j]=complete[i][j];
		while(l.size()>0)
		{
			c=l.remove(rand(l.size()));
			values[c.r][c.c]=0;
			if(!SudokuDLX.legal(values))
				values[c.r][c.c]=complete[c.r][c.c];
		}
		reset();
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
			{
				filled[i][j]=values[i][j]>0;
				if(filled[i][j])
					values[i][j]=0;
			}
		resetGrid(filled);
	}
	
	private void fill(ArrayList<Cell> l)
	{
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				l.add(new Cell(i, j));
	}
	
	private void reset()
	{
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
			{
				for(int k=0; k<9; k++)
					candidates[i][j][k]=true;
				remaining[i][j]=9;
				rRemaining[i][j]=9;
				cRemaining[i][j]=9;
				bRemaining[i][j]=9;
			}
	}
	
	private void resetGrid(boolean[][] filled)
	{
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				if(filled[i][j])
					set(i, j, complete[i][j]-1);
	}
	
	private void fillGrid(boolean[][] filled)
	{
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				values[i][j]=filled[i][j]?complete[i][j]:0;
	}
	
	private Sudoku(ArrayList<Integer> ind)
	{
		this();
		this.ind=ind;
		setValues();
	}
	
	public static Sudoku randomPuzzle()
	{
		Sudoku s=new Sudoku(new ArrayList<>());
		s.randomize(new boolean[9][9]);
		return s;
	}
	
	public String difficulty()
	{
		boolean[][] filled=new boolean[9][9];
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				filled[i][j]=values[i][j]>0;
		String r=easy()?"Easy":medium()?"Medium":hard()?"Hard":extreme()?"Extreme":"Nightmare";
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				if(!filled[i][j])
					values[i][j]=0;
		return r;
	}
	
	public Sudoku(int d)
	{
		this(new ArrayList<>());
		boolean[][] filled=new boolean[9][9];
		if(d==0)
		{
			ArrayList<Cell> l=new ArrayList<>();
			Cell c=null;
			fill(l);
			while(l.size()>0)
			{
				c=l.remove(rand(l.size()));
				filled[c.r][c.c]=false;
				reset();
				for(int i=0; i<9; i++)
					for(int j=0; j<9; j++)
						values[i][j]=0;
				resetGrid(filled);
				filled[c.r][c.c]=!easy();
			}
		}
		else
			for(int dif=4; d!=dif; dif=easy()?0:medium()?1:hard()?2:3)
				randomize(filled);
		fillGrid(filled);
	}
	
	public Sudoku(String p)
	{
		this();
		int l=p.length();
		if(l<81)
			p+="0".repeat(81-l);
		reset();
		for(int r=0, i=0; r<9; r++)
			for(int c=0; c<9; c++)
			{
				int v=p.charAt(i++)-'1';
				if(v>=0&&v<9)
					set(r, c, v);
			}
		complete=SudokuDLX.solution(values);
	}
	
	public Sudoku(int[][] g)
	{
		this();
		reset();
		SudokuSymmetry.applyRandomSymmetry(g);
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				if(g[i][j]!=0)
					set(i, j, g[i][j]-1);
		complete=SudokuDLX.solution(values);
	}
	
	public Sudoku(Sudoku s, int r, int c, int v)
	{
		this();
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
			{
				for(int k=0; k<9; k++)
					candidates[i][j][k]=s.candidates[i][j][k];
				values[i][j]=s.values[i][j];
				remaining[i][j]=s.remaining[i][j];
				rRemaining[i][j]=s.rRemaining[i][j];
				cRemaining[i][j]=s.cRemaining[i][j];
				bRemaining[i][j]=s.bRemaining[i][j];
			}
		solvable=set(r, c, v);
	}
	
	private int setRandom(GridBits[] g, int i)
	{
		int r=ind.get(rand(ind.size()));
		g[i]=PERMS[r];
		ArrayList<Integer> t=new ArrayList<>();
		for(Integer j: ind)
			if(g[i].legal(PERMS[j]))
				t.add(j);
		ind=t;
		return r;
	}
	
	private void setValues()
	{
		GridBits[] g=new GridBits[8];
		complete=new int[9][9];
		int i;
		for(i=0; i<46656; i++)
			ind.add(i);
		for(i=0; i<5; i++)
			setRandom(g, i);
		ArrayList<Integer> s=ind;
		boolean b=true;
		while(b)
		{
			i=setRandom(g, 5);
			if(ind.size()>0)
				setRandom(g, 6);
			if(ind.isEmpty())
				if(s.size()>35) //10=4?
				{
					s.remove((Integer)i);
					ind=s;
				}
				else //lol you failed the 1/1000 chance omg
				{
					setValues();
					return;
				}
			else
				b=false;
		}
		setRandom(g, 7);
		for(int n=0; n<8; n++)
		{
			i=0;
			for(int r=0; r<9; r++)
				for(int c=0; c<9; c++)
					if(g[n].get(i++))
						complete[r][c]=n+1;
		}
		for(int r=0; r<9; r++)
			for(int c=0; c<9; c++)
				if(complete[r][c]==0)
					complete[r][c]=9;
	}
	private void setValues(int[][] v)
	{
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				values[i][j]=v[i][j];
	}
	
	private boolean badRemove(int r, int c, int v)
	{
		if(candidates[r][c][v])
		{
			if(remaining[r][c]==1)
				return true;
			candidates[r][c][v]=false;
			remaining[r][c]--;
			rRemaining[r][v]--;
			cRemaining[c][v]--;
			bRemaining[r/3*3+c/3][v]--;
		}
		return false;
	}
	
	private boolean set(int r, int c, int v)
	{
		int br=r/3*3, bc=c/3, b=br+bc;
		remaining[r][c]=0;
		for(int i=0; i<9; i++)
		{
			if(candidates[r][c][i])
			{
				candidates[r][c][i]=false;
				rRemaining[r][i]--;
				cRemaining[c][i]--;
				bRemaining[b][i]--;
			}
			if(badRemove(i, c, v)||badRemove(r, i, v))
				return false;
		}
		bc*=3;
		for(int i=br, mr=i+3, mc=bc+3; i<mr; i++)
			for(int j=bc; j<mc; j++)
				if(badRemove(i, j, v))
					return false;
		values[r][c]=v+1;
		rRemaining[r][v]=9;
		cRemaining[c][v]=9;
		bRemaining[b][v]=9;
		return true;
	}
	
	private boolean easy()
	{
		boolean b=true, r=true;
		while(b)
		{
			b=false;
			r=true;
			for(int i=0; i<9; i++)
				for(int j=0; j<9; j++)
					if(remaining[i][j]==1)
					{
						for(int v=0; v<9; v++)
							if(candidates[i][j][v])
							{
								if(!set(i, j, v))
								{
									solvable=false;
									return true;
								}
								b=true;
								break;
							}
					}
					else
						r=r&&values[i][j]>0;
		}
		return r;
	}
	
	private boolean medium()
	{
		boolean b=true;
		while(b)
		{
			if(easy())
				return true;
			b=false;
			for(int i=0; i<9; i++)
				for(int v=0; v<9; v++)
					if(rRemaining[i][v]==0||cRemaining[i][v]==0||bRemaining[i][v]==0)
					{
						solvable=false;
						return true;
					}
					else if(rRemaining[i][v]==1)
					{
						for(int c=0; c<9; c++)
							if(candidates[i][c][v])
							{
								if(!set(i, c, v))
								{
									solvable=false;
									return true;
								}
								b=true;
								break;
							}
					}
					else if(cRemaining[i][v]==1)
					{
						for(int r=0; r<9; r++)
							if(candidates[r][i][v])
							{
								if(!set(r, i, v))
								{
									solvable=false;
									return true;
								}
								b=true;
								break;
							}
					}
					else if(bRemaining[i][v]==1)
					{
						for(int r=i/3*3, mr=r+3, bc=i%3*3, mc=bc+3; r<mr; r++)
							for(int c=bc; c<mc; c++)
								if(candidates[r][c][v])
								{
									if(!set(r, c, v))
									{
										solvable=false;
										return true;
									}
									b=true;
									break;
								}
					}
		}
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				if(values[i][j]==0)
					return false;
		return true;
	}
	
	private boolean hard()
	{
		boolean b=true;
		while(b)
		{
			if(medium())
				return true;
			b=false;
			for(int r=0; r<9; r++)
				for(int c=0; c<9; c++)
					if(values[r][c]==0)
						for(int v=0; v<9; v++)
							if(candidates[r][c][v])
							{
								Sudoku s=new Sudoku(this, r, c, v);
								if(s.easy())
									if(s.solvable)
									{
										setValues(s.values);
										return true;
									}
									else
									{
										candidates[r][c][v]=false;
										rRemaining[r][v]--;
										cRemaining[c][v]--;
										bRemaining[r/3*3+c/3][v]--;
										b=true;
										r=9;
										c=9;
										break;
									}
							}
		}
		return false;
	}
	
	private boolean extreme()
	{
		boolean b=true;
		while(b)
		{
			if(medium())
				return true;
			b=false;
			for(int r=0; r<9; r++)
				for(int c=0; c<9; c++)
					if(values[r][c]==0)
						for(int v=0; v<9; v++)
							if(candidates[r][c][v])
							{
								Sudoku s=new Sudoku(this, r, c, v);
								if(s.medium())
									if(s.solvable)
									{
										setValues(s.values);
										return true;
									}
									else
									{
										candidates[r][c][v]=false;
										rRemaining[r][v]--;
										cRemaining[c][v]--;
										bRemaining[r/3*3+c/3][v]--;
										b=true;
										r=9;
										c=9;
										break;
									}
							}
		}
		return false;
	}
	
	public int getValue(int r, int c)
	{
		return values[r][c];
	}
	
	public boolean isCorrect(int r, int c, int v)
	{
		return complete[r][c]==v;
	}
	
	public String toString()
	{
		StringBuilder r=new StringBuilder();
		for(int i=0; i<9; i++)
			for(int j=0; j<9; j++)
				r.append(values[i][j]);
		return r.toString();
	}
	
	public static void main(String[] a) throws Exception
	{
		java.util.Scanner s=new java.util.Scanner(new java.io.File("nightmare.txt"));
		while(s.hasNextLine())
		{
			String p=s.nextLine();
			if(new Sudoku(p).extreme())
				System.out.println(p);
		}
		/*for(int i=Integer.parseInt(a[0]), d; i>0; i--)
		{
			Sudoku s=randomPuzzle();
			//System.out.println(s+" ("+s.difficulty()+")");
			s.extreme();
			System.out.println("Completed: "+s);
		}*/
	}
}