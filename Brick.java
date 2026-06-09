package brickbreaker;

import java.awt.*;

/**
 * Brick — extends GameObject, implements Collidable.
 * NEW features beyond the AI skeleton:
 *   - Multi-hit bricks (health 1-3 parsed from level .txt files)
 *   - Colour shifts as brick takes damage (visual feedback)
 *   - Indestructible "steel" bricks (health = -1)
 *   - Crack overlay drawing for damaged bricks
 *   - Point value varies by brick type
 */
public class Brick extends GameObject implements Collidable {

    // ── Constants ─────────────────────────────────────────────────────────────
    public static final int WIDTH  = 54;
    public static final int HEIGHT = 22;

    // Colour palette indexed by row (matches level files 1-6)
    private static final Color[] ROW_COLORS = {
        new Color(220, 50,  50),   // 1 – red
        new Color(230, 120, 30),   // 2 – orange
        new Color(210, 200, 30),   // 3 – yellow
        new Color(40,  180, 80),   // 4 – green
        new Color(40,  120, 220),  // 5 – blue
        new Color(140, 50,  200)   // 6 – purple
    };

    // ── Fields ────────────────────────────────────────────────────────────────
    private int  maxHealth;
    private int  health;
    private final int pointValue;
    private boolean indestructible;  // steel brick

    // Flash animation when hit
    private int flashTimer = 0;

    public Brick(int x, int y, int health, int colorIndex) {
        super(x, y, WIDTH, HEIGHT, resolveColor(health, colorIndex));
        this.maxHealth     = health;
        this.health        = health;
        this.indestructible = (health < 0);
        this.pointValue    = indestructible ? 0 : (health * 50);
    }

    private static Color resolveColor(int health, int colorIdx) {
        if (health < 0) return new Color(160, 160, 160);  // steel
        int i = Math.max(0, Math.min(colorIdx, ROW_COLORS.length - 1));
        return ROW_COLORS[i];
    }

    // ── Collidable ────────────────────────────────────────────────────────────
    @Override
    public void onCollision(Ball ball) {
        if (!visible) return;
        if (indestructible) { flashTimer = 5; return; }

        health--;
        flashTimer = 6;

        if (health <= 0) {
            visible = false;
        }
    }

    @Override
    public void update() {
        if (flashTimer > 0) flashTimer--;
    }

    // ── Rendering ─────────────────────────────────────────────────────────────
    @Override
    public void draw(Graphics g) {
        if (!visible) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Flash white when hit
        Color drawColor = (flashTimer > 0) ? Color.WHITE : color;

        // Darken as brick takes damage
        if (!indestructible && maxHealth > 1 && health < maxHealth) {
            float ratio = (float) health / maxHealth;
            drawColor = blend(drawColor, Color.BLACK, 1 - ratio * 0.6f);
        }

        // Fill with gradient
        GradientPaint gp = new GradientPaint(
            x, y,     brighten(drawColor, 0.3f),
            x, y + HEIGHT, darken(drawColor, 0.3f));
        g2.setPaint(gp);
        g2.fillRoundRect(x, y, WIDTH, HEIGHT, 5, 5);

        // Highlight gloss
        g2.setColor(new Color(255, 255, 255, 80));
        g2.fillRoundRect(x + 2, y + 2, WIDTH - 4, HEIGHT / 2 - 2, 3, 3);

        // Steel texture
        if (indestructible) {
            g2.setColor(new Color(255, 255, 255, 60));
            for (int i = x + 8; i < x + WIDTH - 4; i += 10)
                g2.drawLine(i, y + 2, i + 4, y + HEIGHT - 2);
        }

        // Crack lines for damaged multi-hit bricks
        if (!indestructible && maxHealth > 1 && health < maxHealth) {
            g2.setColor(new Color(0, 0, 0, 120));
            g2.setStroke(new BasicStroke(1.2f));
            g2.drawLine(x + WIDTH/3, y + 4, x + WIDTH/3 - 3, y + HEIGHT - 4);
            if (health == 1 && maxHealth == 3) {
                g2.drawLine(x + 2*WIDTH/3, y + 3, x + 2*WIDTH/3 + 2, y + HEIGHT - 3);
            }
        }

        // Border
        g2.setColor(new Color(0, 0, 0, 80));
        g2.setStroke(new BasicStroke(1));
        g2.drawRoundRect(x, y, WIDTH, HEIGHT, 5, 5);

        g2.dispose();
    }

    // ── Colour helpers ─────────────────────────────────────────────────────────
    private Color brighten(Color c, float amt) {
        return new Color(
            Math.min(255, (int)(c.getRed()   * (1 + amt))),
            Math.min(255, (int)(c.getGreen() * (1 + amt))),
            Math.min(255, (int)(c.getBlue()  * (1 + amt))));
    }
    private Color darken(Color c, float amt) {
        return new Color(
            Math.max(0, (int)(c.getRed()   * (1 - amt))),
            Math.max(0, (int)(c.getGreen() * (1 - amt))),
            Math.max(0, (int)(c.getBlue()  * (1 - amt))));
    }
    private Color blend(Color a, Color b, float t) {
        return new Color(
            (int)(a.getRed()   * t + b.getRed()   * (1-t)),
            (int)(a.getGreen() * t + b.getGreen() * (1-t)),
            (int)(a.getBlue()  * t + b.getBlue()  * (1-t)));
    }

    // ── Getters ────────────────────────────────────────────────────────────────
    public boolean isDestroyed()    { return !visible && !indestructible; }
    public boolean isIndestructible(){ return indestructible; }
    public int     getPointValue()  { return pointValue; }
    public int     getHealth()      { return health; }
}
