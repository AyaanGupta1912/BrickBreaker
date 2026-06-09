package brickbreaker;

import javax.swing.*;

/**
 * Main — entry point.
 * Creates the JFrame and attaches GamePanel using CardLayout ready for menus.
 */
public class Main {
    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> {
            JFrame frame = new JFrame("Brick Breaker");
            frame.setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
            frame.setResizable(false);

            GamePanel gamePanel = new GamePanel();
            frame.add(gamePanel);
            frame.pack();
            frame.setLocationRelativeTo(null);   // centre on screen
            frame.setVisible(true);

            gamePanel.requestFocusInWindow();
        });
    }
}
