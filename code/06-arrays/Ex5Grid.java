// Exercise 5: a 2D array is an array of arrays. Rows can have different
// lengths (jagged), and deepToString prints the nested contents.
import java.util.Arrays;

public class Ex5Grid {
    public static void main(String[] args) {
        int[][] table = new int[3][4];          // 3 rows, 4 columns, all 0
        for (int r = 0; r < table.length; r++) {
            for (int c = 0; c < table[r].length; c++) {
                table[r][c] = (r + 1) * (c + 1);
            }
        }
        for (int[] row : table) {
            for (int v : row) {
                System.out.printf("%3d", v);
            }
            System.out.println();
        }
        System.out.println("toString on 2D: " + Arrays.toString(table));
        System.out.println("table.length = " + table.length + ", table[0].length = " + table[0].length);

        // Each row is its own array object
        int[][] triangle = new int[4][];        // rows not created yet
        System.out.println("triangle before: " + Arrays.toString(triangle));
        for (int r = 0; r < triangle.length; r++) {
            triangle[r] = new int[r + 1];
            Arrays.fill(triangle[r], r + 1);
        }
        System.out.println("triangle after:  " + Arrays.deepToString(triangle));

        char[][] board = {
            {'X', 'O', 'X'},
            {' ', 'X', 'O'},
            {'O', ' ', 'X'}
        };
        System.out.println("board[1][2] = " + board[1][2]);
        System.out.println("deepToString: " + Arrays.deepToString(board));
    }
}
