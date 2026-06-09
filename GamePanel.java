package brickbreaker;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * GamePanel — the main JPanel.
 * Implements ActionListener (Timer / game loop), KeyListener (input).
 *
 * NEW features beyond the AI skeleton:
 *   1. Multi-ball support — ArrayList<Ball> instead of single Ball
 *   2. Power-up system — ArrayList<PowerUp>; random drop on brick destroy
 *   3. Laser projectiles — ArrayList<Laser>; fired on SPACE when laserMode active
 *   4. Particle system for brick destruction eye candy
 *   5. Multi-level progression — LevelLoader reads .txt files (File I/O)
 *   6. Multi-hit bricks with health and steel bricks
 *   7. Background star field (ArrayList<int[]> of star positions)
 *   8. Game states: MENU, PLAYING, PAUSED, WIN_LEVEL, GAME_OVER, WIN_GAME
 *   9. Score combo multiplier (consecutive bricks without losing a life)
 *  10. HUD with animated score counter
 */
public class GamePanel extends JPanel implements ActionListener, KeyListener {

    // ── Dimensions ────────────────────────────────────────────────────────────
    public static final int PANEL_WIDTH  = 600;
    public static final int PANEL_HEIGHT = 700;

    // ── Game loop ─────────────────────────────────────────────────────────────
    private final Timer gameTimer = new Timer(16, this);   // ~60 FPS

    // ── Game state ────────────────────────────────────────────────────────────
    private enum State { MENU, PLAYING, PAUSED, WIN_LEVEL, GAME_OVER, WIN_GAME }
    private State state = State.MENU;

    // ── Core entities ─────────────────────────────────────────────────────────
    private Paddle         paddle;
    private List<Ball>     balls    = new ArrayList<>();
    private List<Brick>    bricks   = new ArrayList<>();
    private List<PowerUp>  powerUps = new ArrayList<>();
    private List<Laser>    lasers   = new ArrayList<>();
    private Particle.ParticleSystem particles = new Particle.ParticleSystem();

    // ── Scoring ───────────────────────────────────────────────────────────────
    private int          score     = 0;
    private int          lives     = 3;
    private int          combo     = 0;      // consecutive bricks hit
    private int          displayScore = 0;   // animated counter
    private ScoreManager scoreManager = new ScoreManager();

    // ── Levels ────────────────────────────────────────────────────────────────
    private static final int MAX_LEVELS = 4;
    private int currentLevel = 1;

    // ── Laser fire cooldown ───────────────────────────────────────────────────
    private int laserCooldown = 0;
    private static final int LASER_COOLDOWN_TICKS = 20;

    // ── Stars background (ArrayList of [x, y, brightness]) ───────────────────
    private final List<int[]> stars = new ArrayList<>();

    // ── Win/level message timer ────────────────────────────────────────────────
    private int messageTimer = 0;

    private static final Random RNG = new Random();

    // ── Constructor ───────────────────────────────────────────────────────────
    public GamePanel() {
        setPreferredSize(new Dimension(PANEL_WIDTH, PANEL_HEIGHT));
        setBackground(Color.BLACK);
        setFocusable(true);
        addKeyListener(this);

        generateStars();
        initGame();
        gameTimer.start();
    }

    // ── Initialisation ────────────────────────────────────────────────────────

    private void generateStars() {
        stars.clear();
        for (int i = 0; i < 120; i++)
            stars.add(new int[]{RNG.nextInt(PANEL_WIDTH), RNG.nextInt(PANEL_HEIGHT),
                                80 + RNG.nextInt(175)});
    }

    private void initGame() {
        score  = 0;
        lives  = 3;
        combo  = 0;
        displayScore = 0;
        currentLevel = 1;
        loadLevel(currentLevel);
    }

    private void loadLevel(int level) {
        int[][] grid = LevelLoader.loadLevel(level);
        bricks   = LevelLoader.createBricks(grid);
        powerUps = new ArrayList<>();
        lasers   = new ArrayList<>();
        particles = new Particle.ParticleSystem();
        combo    = 0;

        int px = PANEL_WIDTH  / 2 - 45;
        int py = PANEL_HEIGHT - 80;
        paddle = new Paddle(px, py);

        balls = new ArrayList<>();
        Ball b = new Ball(px + 45 - 7, py - 16);
        balls.add(b);
    }

    // ── Game loop ─────────────────────────────────────────────────────────────

    @Override
    public void actionPerformed(ActionEvent e) {
        if (state == State.PLAYING) {
            update();
        }
        // Animate score counter
        if (displayScore < score) displayScore = Math.min(displayScore + 8, score);

        if (messageTimer > 0) messageTimer--;
        repaint();
    }

    private void update() {
        paddle.update();

        // Snap unlaunched balls to paddle
        for (Ball b : balls) {
            if (!b.isLaunched()) {
                b.reset(paddle.getX() + paddle.getWidth() / 2 - 7, paddle.getY() - 16);
            }
        }

        // Update and check launched balls
        List<Ball> deadBalls = new ArrayList<>();
        for (Ball b : balls) {
            if (!b.isLaunched()) continue;
            b.update();
            b.checkWallBounce(PANEL_WIDTH);

            // Paddle collision
            if (b.getBounds().intersects(paddle.getBounds())) {
                b.onPaddleHit(paddle);
                combo = 0;  // reset combo on paddle touch (optional rule)
            }

            // Brick collisions
            for (Brick brick : bricks) {
                if (!brick.isVisible()) continue;
                if (b.getBounds().intersects(brick.getBounds())) {
                    resolveBallBrickCollision(b, brick);
                    break; // one brick per frame to avoid tunnelling
                }
            }

            // Out of bounds
            if (b.isOutOfBounds(PANEL_HEIGHT)) deadBalls.add(b);
        }

        // Remove dead balls
        balls.removeAll(deadBalls);
        if (balls.isEmpty()) {
            loseLife();
            return;
        }

        // Power-ups
        updatePowerUps();

        // Lasers
        updateLasers();

        // Particles
        particles.updateAll();

        // Laser cooldown
        if (laserCooldown > 0) laserCooldown--;

        // Win check
        if (allBricksCleared()) {
            if (currentLevel >= MAX_LEVELS) {
                endGame(true);
            } else {
                currentLevel++;
                state = State.WIN_LEVEL;
                messageTimer = 120;
            }
        }
    }

    private void resolveBallBrickCollision(Ball ball, Brick brick) {
        // Determine which face was hit (top/bottom vs left/right)
        Rectangle bb = ball.getBounds();
        Rectangle br = brick.getBounds();

        double overlapLeft   = (bb.x + bb.width)  - br.x;
        double overlapRight  = (br.x + br.width)  - bb.x;
        double overlapTop    = (bb.y + bb.height)  - br.y;
        double overlapBottom = (br.y + br.height)  - bb.y;

        double minOverlapX = Math.min(overlapLeft,  overlapRight);
        double minOverlapY = Math.min(overlapTop,   overlapBottom);

        if (minOverlapX < minOverlapY)
            ball.reverseX();
        else
            ball.reverseY();

        int prevHealth = brick.getHealth();
        brick.onCollision(ball);

        if (brick.isDestroyed()) {
            combo++;
            int earned = brick.getPointValue() * combo;
            score += earned;
            scoreManager.checkAndUpdate(score);

            // Particles
            particles.burst(brick.getX() + Brick.WIDTH/2, brick.getY() + Brick.HEIGHT/2,
                            brick.getColor(), 18);

            // Random power-up drop (~25% chance)
            if (RNG.nextInt(4) == 0) spawnPowerUp(brick);
        }
    }

    private void spawnPowerUp(Brick brick) {
        int px = brick.getX() + Brick.WIDTH  / 2 - PowerUp.PU_WIDTH  / 2;
        int py = brick.getY() + Brick.HEIGHT / 2 - PowerUp.PU_HEIGHT / 2;
        int roll = RNG.nextInt(4);
        PowerUp pu = switch (roll) {
            case 0 -> new PowerUp.ExpandPaddlePowerUp(px, py);
            case 1 -> new PowerUp.MultiBallPowerUp(px, py);
            case 2 -> new PowerUp.LaserPowerUp(px, py);
            default -> new PowerUp.SlowBallPowerUp(px, py);
        };
        powerUps.add(pu);
    }

    private void updatePowerUps() {
        Iterator<PowerUp> it = powerUps.iterator();
        while (it.hasNext()) {
            PowerUp pu = it.next();
            pu.update();
            if (pu.getBounds().intersects(paddle.getBounds())) {
                pu.apply(paddle, balls);
                it.remove();
            } else if (pu.isOffScreen(PANEL_HEIGHT)) {
                it.remove();
            }
        }
    }

    private void updateLasers() {
        Iterator<Laser> it = lasers.iterator();
        while (it.hasNext()) {
            Laser laser = it.next();
            laser.update();
            if (!laser.isVisible()) { it.remove(); continue; }

            boolean hit = false;
            for (Brick brick : bricks) {
                if (laser.checkBrickHit(brick)) {
                    if (brick.isDestroyed()) {
                        combo++;
                        score += brick.getPointValue() * combo;
                        particles.burst(brick.getX() + Brick.WIDTH/2, brick.getY() + Brick.HEIGHT/2,
                                        brick.getColor(), 12);
                        if (RNG.nextInt(5) == 0) spawnPowerUp(brick);
                    }
                    hit = true;
                    break;
                }
            }
            if (hit) { it.remove(); }
        }
    }

    private void loseLife() {
        lives--;
        combo = 0;
        if (lives <= 0) {
            endGame(false);
        } else {
            // Reset only the ball; keep bricks / score
            int px = paddle.getX() + paddle.getWidth() / 2 - 7;
            int py = paddle.getY() - 16;
            balls.clear();
            Ball b = new Ball(px, py);
            balls.add(b);
        }
    }

    private void endGame(boolean won) {
        scoreManager.saveHighScore(score);
        state = won ? State.WIN_GAME : State.GAME_OVER;
        messageTimer = 300;
    }

    private boolean allBricksCleared() {
        for (Brick b : bricks)
            if (b.isVisible() && !b.isIndestructible()) return false;
        return true;
    }

    // ── Painting ──────────────────────────────────────────────────────────────

    @Override
    protected void paintComponent(Graphics g) {
        super.paintComponent(g);
        Graphics2D g2 = (Graphics2D) g;
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        drawBackground(g2);

        switch (state) {
            case MENU      -> drawMenu(g2);
            case PLAYING   -> drawGame(g2);
            case PAUSED    -> { drawGame(g2); drawPauseOverlay(g2); }
            case WIN_LEVEL -> { drawGame(g2); drawLevelComplete(g2); }
            case WIN_GAME  -> drawEndScreen(g2, true);
            case GAME_OVER -> drawEndScreen(g2, false);
        }
    }

    private void drawBackground(Graphics2D g2) {
        // Deep space gradient
        GradientPaint bg = new GradientPaint(
            0, 0,            new Color(5, 5, 25),
            0, PANEL_HEIGHT, new Color(10, 10, 45));
        g2.setPaint(bg);
        g2.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);

        // Stars
        for (int[] star : stars) {
            int alpha = star[2];
            g2.setColor(new Color(255, 255, 255, alpha));
            g2.fillOval(star[0], star[1], 2, 2);
        }
    }

    private void drawHUD(Graphics2D g2) {
        // HUD bar background
        g2.setColor(new Color(0, 0, 0, 160));
        g2.fillRoundRect(5, 5, PANEL_WIDTH - 10, 55, 10, 10);

        g2.setFont(new Font("Courier New", Font.BOLD, 14));

        // Score
        g2.setColor(new Color(255, 220, 60));
        g2.drawString("SCORE", 20, 25);
        g2.setFont(new Font("Courier New", Font.BOLD, 20));
        g2.drawString(String.format("%06d", displayScore), 20, 48);

        // Lives
        g2.setFont(new Font("Courier New", Font.BOLD, 14));
        g2.setColor(new Color(255, 120, 120));
        g2.drawString("LIVES", PANEL_WIDTH / 2 - 30, 25);
        g2.setFont(new Font("Arial", Font.BOLD, 22));
        StringBuilder hearts = new StringBuilder();
        for (int i = 0; i < lives; i++) hearts.append("♥ ");
        g2.drawString(hearts.toString().trim(), PANEL_WIDTH / 2 - 30, 48);

        // High score
        g2.setFont(new Font("Courier New", Font.BOLD, 14));
        g2.setColor(new Color(100, 200, 255));
        g2.drawString("HI-SCORE", PANEL_WIDTH - 130, 25);
        g2.setFont(new Font("Courier New", Font.BOLD, 20));
        g2.drawString(String.format("%06d", scoreManager.getHighScore()), PANEL_WIDTH - 130, 48);

        // Level indicator
        g2.setFont(new Font("Courier New", Font.BOLD, 12));
        g2.setColor(new Color(180, 180, 180));
        g2.drawString("LVL " + currentLevel, PANEL_WIDTH / 2 - 20, 65);

        // Combo indicator
        if (combo >= 3) {
            g2.setFont(new Font("Arial", Font.BOLD, 13));
            g2.setColor(new Color(255, 140, 0));
            g2.drawString("COMBO x" + combo + "!", PANEL_WIDTH - 110, 65);
        }
    }

    private void drawGame(Graphics2D g2) {
        drawHUD(g2);
        for (Brick b   : bricks)   b.draw(g2);
        for (PowerUp p : powerUps) p.draw(g2);
        for (Laser l   : lasers)   l.draw(g2);
        for (Ball b    : balls)    b.draw(g2);
        paddle.draw(g2);
        particles.drawAll(g2);

        // "Press SPACE to launch" hint
        for (Ball b : balls) {
            if (!b.isLaunched()) {
                g2.setFont(new Font("Arial", Font.PLAIN, 13));
                g2.setColor(new Color(200, 200, 200, 180));
                g2.drawString("SPACE to launch", PANEL_WIDTH / 2 - 60, PANEL_HEIGHT - 45);
                break;
            }
        }
        if (paddle.isLaserMode()) {
            g2.setFont(new Font("Arial", Font.BOLD, 12));
            g2.setColor(new Color(255, 80, 80, 200));
            g2.drawString("SPACE — FIRE LASER", PANEL_WIDTH / 2 - 70, PANEL_HEIGHT - 45);
        }
    }

    private void drawMenu(Graphics2D g2) {
        // Title
        g2.setFont(new Font("Arial", Font.BOLD, 52));
        GradientPaint titleGrad = new GradientPaint(
            150, 180, new Color(255, 180, 40),
            450, 230, new Color(255, 80,  80));
        g2.setPaint(titleGrad);
        drawCentred(g2, "BRICK", PANEL_HEIGHT / 2 - 100);

        g2.setPaint(titleGrad);
        drawCentred(g2, "BREAKER", PANEL_HEIGHT / 2 - 45);

        g2.setFont(new Font("Courier New", Font.PLAIN, 15));
        g2.setColor(new Color(180, 180, 255));
        drawCentred(g2, "← → Move  |  SPACE Launch / Laser  |  P Pause", PANEL_HEIGHT / 2 + 30);

        g2.setFont(new Font("Arial", Font.BOLD, 18));
        g2.setColor(new Color(100, 230, 120));
        drawCentred(g2, "[ PRESS ENTER TO START ]", PANEL_HEIGHT / 2 + 80);

        g2.setFont(new Font("Courier New", Font.PLAIN, 13));
        g2.setColor(new Color(150, 150, 200));
        drawCentred(g2, "HI-SCORE: " + String.format("%06d", scoreManager.getHighScore()),
                    PANEL_HEIGHT / 2 + 130);
    }

    private void drawPauseOverlay(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
        g2.setFont(new Font("Arial", Font.BOLD, 44));
        g2.setColor(Color.WHITE);
        drawCentred(g2, "PAUSED", PANEL_HEIGHT / 2 - 20);
        g2.setFont(new Font("Arial", Font.PLAIN, 16));
        g2.setColor(new Color(200, 200, 200));
        drawCentred(g2, "Press P to resume", PANEL_HEIGHT / 2 + 30);
    }

    private void drawLevelComplete(Graphics2D g2) {
        g2.setColor(new Color(0, 0, 0, 140));
        g2.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);
        g2.setFont(new Font("Arial", Font.BOLD, 40));
        g2.setColor(new Color(100, 230, 120));
        drawCentred(g2, "LEVEL " + (currentLevel - 1) + " CLEAR!", PANEL_HEIGHT / 2 - 30);
        g2.setFont(new Font("Arial", Font.PLAIN, 18));
        g2.setColor(Color.WHITE);
        drawCentred(g2, "Get ready for Level " + currentLevel + "...", PANEL_HEIGHT / 2 + 20);

        if (messageTimer <= 0) {
            loadLevel(currentLevel);
            state = State.PLAYING;
        }
    }

    private void drawEndScreen(Graphics2D g2, boolean won) {
        g2.setColor(new Color(0, 0, 0, 180));
        g2.fillRect(0, 0, PANEL_WIDTH, PANEL_HEIGHT);

        g2.setFont(new Font("Arial", Font.BOLD, 50));
        g2.setColor(won ? new Color(100, 230, 120) : new Color(230, 80, 80));
        drawCentred(g2, won ? "YOU WIN!" : "GAME OVER", PANEL_HEIGHT / 2 - 70);

        g2.setFont(new Font("Courier New", Font.BOLD, 22));
        g2.setColor(new Color(255, 220, 60));
        drawCentred(g2, "SCORE: " + String.format("%06d", score), PANEL_HEIGHT / 2 - 10);

        if (score >= scoreManager.getHighScore()) {
            g2.setFont(new Font("Arial", Font.BOLD, 18));
            g2.setColor(new Color(255, 180, 40));
            drawCentred(g2, "NEW HIGH SCORE!", PANEL_HEIGHT / 2 + 30);
        }

        g2.setFont(new Font("Arial", Font.PLAIN, 16));
        g2.setColor(new Color(200, 200, 200));
        drawCentred(g2, "Press ENTER to play again", PANEL_HEIGHT / 2 + 80);
    }

    private void drawCentred(Graphics2D g2, String text, int y) {
        FontMetrics fm = g2.getFontMetrics();
        int x = (PANEL_WIDTH - fm.stringWidth(text)) / 2;
        g2.drawString(text, x, y);
    }

    // ── KeyListener ───────────────────────────────────────────────────────────

    @Override
    public void keyPressed(KeyEvent e) {
        int code = e.getKeyCode();

        switch (state) {
            case MENU -> {
                if (code == KeyEvent.VK_ENTER) { state = State.PLAYING; }
            }
            case PLAYING -> {
                if (code == KeyEvent.VK_LEFT)  paddle.setMovingLeft(true);
                if (code == KeyEvent.VK_RIGHT) paddle.setMovingRight(true);
                if (code == KeyEvent.VK_SPACE) {
                    // Launch ball if not yet launched
                    boolean allLaunched = true;
                    for (Ball b : balls) {
                        if (!b.isLaunched()) { b.launch(); allLaunched = false; break; }
                    }
                    // Fire laser if all balls are already launched and laser mode active
                    if (allLaunched && paddle.isLaserMode() && laserCooldown == 0) {
                        fireLasers();
                        laserCooldown = LASER_COOLDOWN_TICKS;
                    }
                }
                if (code == KeyEvent.VK_P) state = State.PAUSED;
            }
            case PAUSED -> {
                if (code == KeyEvent.VK_P) state = State.PLAYING;
            }
            case GAME_OVER, WIN_GAME -> {
                if (code == KeyEvent.VK_ENTER) { initGame(); state = State.PLAYING; }
            }
        }
    }

    private void fireLasers() {
        int lx = paddle.getX() + paddle.getWidth() / 4;
        int rx = paddle.getX() + 3 * paddle.getWidth() / 4;
        int ly = paddle.getY() - 18;
        lasers.add(new Laser(lx, ly));
        lasers.add(new Laser(rx, ly));
    }

    @Override
    public void keyReleased(KeyEvent e) {
        if (e.getKeyCode() == KeyEvent.VK_LEFT)  paddle.setMovingLeft(false);
        if (e.getKeyCode() == KeyEvent.VK_RIGHT) paddle.setMovingRight(false);
    }

    @Override
    public void keyTyped(KeyEvent e) {}
}
