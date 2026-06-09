package brickbreaker;

import java.awt.*;
import java.util.List;

/**
 * PowerUp — abstract base, extends GameObject (polymorphism demo).
 * Concrete subclasses: ExpandPaddlePowerUp, MultiBallPowerUp, LaserPowerUp, SlowBallPowerUp.
 * Power-ups fall from destroyed bricks and are collected by paddle contact.
 */
public abstract class PowerUp extends GameObject {

    protected char symbol;    // single char drawn on the capsule
    protected String label;   // e.g. "EXPAND"

    protected static final int PU_WIDTH  = 30;
    protected static final int PU_HEIGHT = 18;
    private   static final int FALL_SPEED = 2;

    public PowerUp(int x, int y, Color color, char symbol, String label) {
        super(x, y, PU_WIDTH, PU_HEIGHT, color);
        this.symbol = symbol;
        this.label  = label;
    }

    @Override
    public void update() {
        y += FALL_SPEED;
    }

    /** Apply this power-up's effect to the game state */
    public abstract void apply(Paddle paddle, List<Ball> balls);

    public boolean isOffScreen(int panelHeight) {
        return y > panelHeight;
    }

    @Override
    public void draw(Graphics g) {
        if (!visible) return;
        Graphics2D g2 = (Graphics2D) g.create();
        g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);

        // Capsule body
        GradientPaint gp = new GradientPaint(
            x, y,            color.brighter(),
            x, y + PU_HEIGHT, color.darker());
        g2.setPaint(gp);
        g2.fillRoundRect(x, y, PU_WIDTH, PU_HEIGHT, PU_HEIGHT, PU_HEIGHT);

        // Border
        g2.setColor(Color.WHITE);
        g2.setStroke(new BasicStroke(1.5f));
        g2.drawRoundRect(x, y, PU_WIDTH, PU_HEIGHT, PU_HEIGHT, PU_HEIGHT);

        // Symbol
        g2.setFont(new Font("Arial", Font.BOLD, 12));
        FontMetrics fm = g2.getFontMetrics();
        String s = String.valueOf(symbol);
        int sx = x + (PU_WIDTH  - fm.stringWidth(s)) / 2;
        int sy = y + (PU_HEIGHT + fm.getAscent() - fm.getDescent()) / 2;
        g2.setColor(Color.WHITE);
        g2.drawString(s, sx, sy);
        g2.dispose();
    }

    // ── Concrete subclasses ────────────────────────────────────────────────────

    /** Expands the paddle for 5 seconds */
    public static class ExpandPaddlePowerUp extends PowerUp {
        public ExpandPaddlePowerUp(int x, int y) {
            super(x, y, new Color(30, 180, 120), 'E', "EXPAND");
        }
        @Override
        public void apply(Paddle paddle, List<Ball> balls) {
            paddle.applyExpand(300);  // 300 ticks @ 60fps ≈ 5 s
        }
    }

    /** Spawns an extra ball */
    public static class MultiBallPowerUp extends PowerUp {
        public MultiBallPowerUp(int x, int y) {
            super(x, y, new Color(200, 80, 200), 'M', "MULTI");
        }
        @Override
        public void apply(Paddle paddle, List<Ball> balls) {
            if (!balls.isEmpty()) {
                Ball original = balls.get(0);
                Ball extra = new Ball(original.getX(), original.getY());
                extra.launch();
                extra.setDx(-original.getDx());
                extra.setDy( original.getDy());
                balls.add(extra);
            }
        }
    }

    /** Activates laser mode on the paddle */
    public static class LaserPowerUp extends PowerUp {
        public LaserPowerUp(int x, int y) {
            super(x, y, new Color(230, 40, 40), 'L', "LASER");
        }
        @Override
        public void apply(Paddle paddle, List<Ball> balls) {
            paddle.applyLaser(360);  // ~6 s
        }
    }

    /** Slows all balls for 5 seconds */
    public static class SlowBallPowerUp extends PowerUp {
        public SlowBallPowerUp(int x, int y) {
            super(x, y, new Color(60, 180, 230), 'S', "SLOW");
        }
        @Override
        public void apply(Paddle paddle, List<Ball> balls) {
            for (Ball b : balls) {
                double dx = b.getDx() * 0.55;
                double dy = b.getDy() * 0.55;
                b.setDx(dx);
                b.setDy(dy);
            }
        }
    }
}
