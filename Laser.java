package brickbreaker;

import java.awt.*;

/**
 * Laser — a projectile fired upward from the paddle when LaserPowerUp is active.
 * Extends GameObject; implements Collidable.
 * Destroyed on first brick hit.
 */
public class Laser extends GameObject implements Collidable {

    private static final int SPEED = 10;

    public Laser(int x, int y) {
        super(x, y, 4, 18, new Color(255, 80, 80));
    }

    @Override
    public void update() {
        y -= SPEED;
        if (y < 0) visible = false;
    }

    @Override
    public void onCollision(Ball ball) { /* lasers don't interact with balls */ }

    /** Returns true if this laser hit and destroyed the given brick */
    public boolean checkBrickHit(Brick brick) {
        if (!visible || !brick.isVisible() || brick.isIndestructible()) return false;
        if (getBounds().intersects(brick.getBounds())) {
            brick.onCollision(null);   // null ball — laser hit
            visible = false;
            return true;
        }
        return false;
    }

    @Override
    public void draw(Graphics g) {
        if (!visible) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Glow
        g2.setColor(new Color(255, 100, 100, 80));
        g2.fillRoundRect(x - 3, y, width + 6, height, 4, 4);

        // Core
        GradientPaint gp = new GradientPaint(x, y, Color.WHITE, x, y + height, color);
        g2.setPaint(gp);
        g2.fillRoundRect(x, y, width, height, 3, 3);
        g2.dispose();
    }
}
