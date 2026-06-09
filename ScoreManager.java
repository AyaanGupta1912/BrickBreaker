package brickbreaker;

import java.io.*;
import java.nio.file.*;

/**
 * ScoreManager — File I/O for persisted high scores.
 * Uses BufferedReader / BufferedWriter (as required by the project spec).
 * scores.txt is created automatically on the first save.
 */
public class ScoreManager {

    private static final String SCORE_FILE = "scores.txt";
    private int highScore = 0;

    public ScoreManager() {
        highScore = loadHighScore();
    }

    /**
     * Read the high score from scores.txt.
     * Returns 0 if the file does not exist or cannot be parsed.
     */
    public int loadHighScore() {
        File f = new File(SCORE_FILE);
        if (!f.exists()) return 0;

        try (BufferedReader br = new BufferedReader(new FileReader(f))) {
            String line = br.readLine();
            if (line != null) return Integer.parseInt(line.trim());
        } catch (IOException | NumberFormatException e) {
            System.err.println("ScoreManager: could not load high score — " + e.getMessage());
        }
        return 0;
    }

    /**
     * Write the given score to scores.txt if it beats the current high score.
     */
    public void saveHighScore(int score) {
        if (score <= highScore) return;
        highScore = score;
        try (BufferedWriter bw = new BufferedWriter(new FileWriter(SCORE_FILE))) {
            bw.write(String.valueOf(score));
            bw.newLine();
        } catch (IOException e) {
            System.err.println("ScoreManager: could not save high score — " + e.getMessage());
        }
    }

    public int getHighScore() { return highScore; }

    /** Update in-memory high score if the provided score exceeds it */
    public void checkAndUpdate(int score) {
        if (score > highScore) {
            highScore = score;
        }
    }
}
