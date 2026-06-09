package brickbreaker;

import java.awt.*;
import java.util.LinkedList;

/**
 * Ball — extends GameObject.
 * NEW features added beyond the AI skeleton:
 *   - Speed cap so the ball never becomes unplayable
 *   - Speed-up each time the ball hits the paddle (progressive difficulty)
 *   - Visual trail stored in a LinkedList (complex data structure)
 *   - "Sticky" launch state: ball sits on paddle until SPACE is pressed
 *   - Gradient glow render using Graphics2D
 */
public class Ball extends GameObject {

    // ── Velocity ──────────────────────────────────────────────────────────────
    private double dx;
    private double dy;
    private static final double BASE_SPEED    = 4.0;
    private static final double MAX_SPEED     = 9.0;
    private static final double SPEED_INCREMENT = 0.15;

    // ── State ─────────────────────────────────────────────────────────────────
    private boolean launched;     // false = stuck to paddle at launch
    private int paddleHits;       // count of paddle hits this life

    // ── Trail effect (LinkedList of past positions) ───────────────────────────
    private static final int TRAIL_LENGTH = 10;
    private final LinkedList<Point> trail = new LinkedList<>();

    public Ball(int x, int y) {
        super(x, y, 14, 14, new Color(255, 240, 100));
        reset(x, y);
    }

    /** Reset to a position (called on new life) */
    public void reset(int x, int y) {
        this.x       = x;
        this.y       = y;
        this.dx      = BASE_SPEED;
        this.dy      = -BASE_SPEED;
        this.launched = false;
        this.paddleHits = 0;
        trail.clear();
    }

    /** Move the ball one tick; only moves after launch */
    @Override
    public void update() {
        if (!launched) return;

        // Record trail position
        trail.addFirst(new Point(x + width / 2, y + height / 2));
        if (trail.size() > TRAIL_LENGTH) trail.removeLast();

        x += (int) dx;
        y += (int) dy;
    }

    /** Bounce off left/right walls */
    public void checkWallBounce(int panelWidth) {
        if (x <= 0)                  { x = 0;                    dx = Math.abs(dx); }
        if (x + width >= panelWidth) { x = panelWidth - width;   dx = -Math.abs(dx); }
        if (y <= 0)                  { y = 0;                    dy = Math.abs(dy); }
    }

    /** True when the ball has fallen past the bottom of the panel */
    public boolean isOutOfBounds(int panelHeight) {
        return y > panelHeight;
    }

    /** Called when the ball hits the paddle */
    public void onPaddleHit(Paddle paddle) {
        // Reflect vertically
        dy = -Math.abs(dy);

        // Slight horizontal influence based on hit position
        int ballCenter   = x + width / 2;
        int paddleCenter = paddle.getX() + paddle.getWidth() / 2;
        double offset    = (ballCenter - paddleCenter) / (double)(paddle.getWidth() / 2);
        dx = offset * getCurrentSpeed();

        // Speed up
        paddleHits++;
        if (paddleHits % 3 == 0) increaseSpeed();
    }

    /** Increase speed by one increment, capped at MAX_SPEED */
    public void increaseSpeed() {
        double speed = getCurrentSpeed();
        if (speed < MAX_SPEED) {
            speed = Math.min(speed + SPEED_INCREMENT, MAX_SPEED);
            normalizeVelocity(speed);
        }
    }

    private void normalizeVelocity(double targetSpeed) {
        double len = Math.sqrt(dx * dx + dy * dy);
        if (len == 0) return;
        dx = dx / len * targetSpeed;
        dy = dy / len * targetSpeed;
    }

    private double getCurrentSpeed() {
        return Math.sqrt(dx * dx + dy * dy);
    }

    public void reverseX() { dx = -dx; }
    public void reverseY() { dy = -dy; }

    public boolean isLaunched() { return launched; }
    public void launch()        { launched = true; }

    // ── Rendering ─────────────────────────────────────────────────────────────
    @Override
    public void draw(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Draw trail (fading circles)
        for (int i = 0; i < trail.size(); i++) {
            Point p = trail.get(i);
            int alpha = (int)(180 * (1.0 - (double)i / trail.size()));
            int r = width / 2 - i / 3;
            if (r < 2) break;
            g2.setColor(new Color(255, 200, 60, alpha));
            g2.fillOval(p.x - r, p.y - r, r * 2, r * 2);
        }

        // Draw ball with gradient glow
        RadialGradientPaint glow = new RadialGradientPaint(
            x + width / 2f, y + height / 2f, width / 2f,
            new float[]{0f, 1f},
            new Color[]{Color.WHITE, new Color(255, 200, 50)}
        );
        g2.setPaint(glow);
        g2.fillOval(x, y, width, height);
        g2.dispose();
    }

    // Getters for physics
    public double getDx() { return dx; }
    public double getDy() { return dy; }
    public void setDx(double dx) { this.dx = dx; }
    public void setDy(double dy) { this.dy = dy; }
}
