package brickbreaker;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * LevelLoader — reads level map .txt files into a 2D int array.
 *
 * File format (each cell separated by spaces):
 *   0 = empty
 *   1-3 = brick with that much health (colour = row index mod 6)
 *  -1 = indestructible steel brick
 *
 * Example file (level1.txt):
 *   1 1 1 1 1 1 1 1 1 1
 *   1 1 1 1 1 1 1 1 1 1
 *   2 2 2 2 2 2 2 2 2 2
 *   2 2 2 2 2 2 2 2 2 2
 *   3 3 3 3 3 3 3 3 3 3
 *   1 0 1 0 1 0 1 0 1 0
 *
 * Uses BufferedReader (File I/O requirement).
 * Stores result in a 2D int array (Complex Data Structures requirement).
 */
public class LevelLoader {

    public static final int COLS = 10;
    public static final int ROWS = 6;

    /**
     * Load a level from a classpath resource.
     * Falls back to a hard-coded default if the file cannot be read.
     *
     * @param levelNumber  1-based level number (loads "levelN.txt")
     * @return 2D int array [row][col]
     */
    public static int[][] loadLevel(int levelNumber) {
        String resourcePath = "/levels/level" + levelNumber + ".txt";
        try (InputStream is = LevelLoader.class.getResourceAsStream(resourcePath)) {
            if (is != null) {
                return parseStream(is);
            }
        } catch (IOException e) {
            System.err.println("LevelLoader: could not read " + resourcePath + "; using default.");
        }
        return generateDefault(levelNumber);
    }

    /** Parse a stream of space-separated integers into a 2D grid */
    private static int[][] parseStream(InputStream is) throws IOException {
        int[][] grid = new int[ROWS][COLS];
        try (BufferedReader br = new BufferedReader(new InputStreamReader(is))) {
            for (int row = 0; row < ROWS; row++) {
                String line = br.readLine();
                if (line == null) break;
                String[] tokens = line.trim().split("\\s+");
                for (int col = 0; col < Math.min(COLS, tokens.length); col++) {
                    try { grid[row][col] = Integer.parseInt(tokens[col]); }
                    catch (NumberFormatException ignored) {}
                }
            }
        }
        return grid;
    }

    /**
     * Programmatically generate a level layout when no file is present.
     * Each level is progressively harder.
     */
    public static int[][] generateDefault(int levelNumber) {
        int[][] grid = new int[ROWS][COLS];
        switch (levelNumber % 4) {
            case 1 -> {
                // Level 1: simple 1-hit bricks
                for (int r = 0; r < ROWS; r++)
                    for (int c = 0; c < COLS; c++)
                        grid[r][c] = (r < 4) ? 1 : 0;
            }
            case 2 -> {
                // Level 2: mixed 1 and 2-hit bricks
                for (int r = 0; r < ROWS; r++)
                    for (int c = 0; c < COLS; c++)
                        grid[r][c] = (r < 2) ? 1 : (r < 5) ? 2 : 0;
            }
            case 3 -> {
                // Level 3: diamond pattern with steel corners
                for (int r = 0; r < ROWS; r++)
                    for (int c = 0; c < COLS; c++) {
                        if ((r == 0 || r == ROWS-1) && (c == 0 || c == COLS-1))
                            grid[r][c] = -1;  // steel
                        else
                            grid[r][c] = (r + c) % 3 == 0 ? 3 : 2;
                    }
            }
            default -> {
                // Level 4+: full grid with steel row and 3-hit bricks
                for (int r = 0; r < ROWS; r++)
                    for (int c = 0; c < COLS; c++)
                        grid[r][c] = (r == 0) ? -1 : 3;
            }
        }
        return grid;
    }

    /**
     * Convert a 2D int grid into a list of Brick objects positioned in the play area.
     * Top-left brick offset: (30, 80); gap between bricks: 2 px.
     */
    public static List<Brick> createBricks(int[][] grid) {
        List<Brick> bricks = new ArrayList<>();
        int offsetX = 30;
        int offsetY = 80;
        int gapX    = 2;
        int gapY    = 6;

        for (int row = 0; row < grid.length; row++) {
            for (int col = 0; col < grid[row].length; col++) {
                int health = grid[row][col];
                if (health == 0) continue;
                int bx = offsetX + col * (Brick.WIDTH  + gapX);
                int by = offsetY + row * (Brick.HEIGHT + gapY);
                bricks.add(new Brick(bx, by, health, row));
            }
        }
        return bricks;
    }
}
