package brickbreaker;

import java.awt.*;

/**
 * Paddle — extends GameObject.
 * NEW features beyond the AI skeleton:
 *   - Smooth movement (velocity-based, not instant jump)
 *   - ExpandPaddle power-up support (temporary width change)
 *   - Glowing gradient render
 *   - Laser mode flag for LaserPowerUp
 */
public class Paddle extends GameObject {

    private static final int DEFAULT_WIDTH  = 90;
    private static final int DEFAULT_HEIGHT = 12;
    private static final int MOVE_SPEED     = 6;
    private static final int PANEL_WIDTH    = 600;

    // Movement flags (set by KeyListener)
    private boolean movingLeft;
    private boolean movingRight;

    // Power-up state
    private int    expandedWidth = DEFAULT_WIDTH;
    private int    expandTimer   = 0;          // ticks remaining at expanded width
    private boolean laserMode    = false;
    private int    laserTimer    = 0;

    public Paddle(int startX, int y) {
        super(startX, y, DEFAULT_WIDTH, DEFAULT_HEIGHT, new Color(80, 160, 255));
    }

    @Override
    public void update() {
        // Smooth movement
        if (movingLeft  && x > 0)                   x -= MOVE_SPEED;
        if (movingRight && x + width < PANEL_WIDTH)  x += MOVE_SPEED;

        // Tick down power-up timers
        if (expandTimer > 0) {
            expandTimer--;
            if (expandTimer == 0) {
                width = DEFAULT_WIDTH;
                // Prevent paddle from sticking outside bounds
                if (x + width > PANEL_WIDTH) x = PANEL_WIDTH - width;
            }
        }
        if (laserTimer > 0) {
            laserTimer--;
            if (laserTimer == 0) laserMode = false;
        }
    }

    /** Expand the paddle for the given number of game ticks (~5 s at 60 fps) */
    public void applyExpand(int durationTicks) {
        width = Math.min(DEFAULT_WIDTH + 50, 160);
        expandTimer = durationTicks;
    }

    /** Activate laser mode */
    public void applyLaser(int durationTicks) {
        laserMode  = true;
        laserTimer = durationTicks;
    }

    public boolean isLaserMode()   { return laserMode; }
    public void setMovingLeft(boolean b)  { movingLeft  = b; }
    public void setMovingRight(boolean b) { movingRight = b; }

    @Override
    public void draw(Graphics g) {
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Gradient body
        Color top    = laserMode ? new Color(255, 80,  80)  : new Color(100, 180, 255);
        Color bottom = laserMode ? new Color(200, 20,  20)  : new Color(20,  80, 200);
        GradientPaint gp = new GradientPaint(x, y, top, x, y + height, bottom);
        g2.setPaint(gp);
        g2.fillRoundRect(x, y, width, height, 8, 8);

        // Highlight line
        g2.setColor(new Color(255, 255, 255, 120));
        g2.setStroke(new BasicStroke(2));
        g2.drawLine(x + 4, y + 3, x + width - 4, y + 3);

        g2.dispose();
    }
}
