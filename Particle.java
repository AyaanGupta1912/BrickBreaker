package brickbreaker;

import java.awt.*;
import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;
import java.util.Random;

/**
 * Particle — a tiny visual debris piece spawned when a brick is destroyed.
 * Uses an ArrayList<Particle> managed by ParticleSystem.
 * Demonstrates ArrayList<T> as a complex data structure in the write-up.
 */
public class Particle {

    private double x, y;
    private double vx, vy;
    private int    life;          // remaining ticks
    private final int maxLife;
    private final Color color;
    private final int  size;

    private static final Random RNG = new Random();

    public Particle(double x, double y, Color baseColor) {
        this.x       = x;
        this.y       = y;
        double angle = RNG.nextDouble() * Math.PI * 2;
        double speed = 1.5 + RNG.nextDouble() * 3.5;
        this.vx      = Math.cos(angle) * speed;
        this.vy      = Math.sin(angle) * speed - 1;   // slight upward bias
        this.maxLife = 25 + RNG.nextInt(20);
        this.life    = maxLife;
        this.size    = 3 + RNG.nextInt(4);
        // Randomise colour slightly
        this.color   = new Color(
            clamp(baseColor.getRed()   + RNG.nextInt(60) - 30),
            clamp(baseColor.getGreen() + RNG.nextInt(60) - 30),
            clamp(baseColor.getBlue()  + RNG.nextInt(60) - 30));
    }

    public void update() {
        x   += vx;
        y   += vy;
        vy  += 0.18;   // gravity
        vx  *= 0.96;   // air resistance
        life--;
    }

    public boolean isDead() { return life <= 0; }

    public void draw(Graphics2D g2) {
        float alpha = (float) life / maxLife;
        g2.setColor(new Color(color.getRed(), color.getGreen(), color.getBlue(),
                              (int)(alpha * 220)));
        g2.fillOval((int)x - size/2, (int)y - size/2, size, size);
    }

    private static int clamp(int v) { return Math.max(0, Math.min(255, v)); }

    // ── ParticleSystem helper ─────────────────────────────────────────────────
    public static class ParticleSystem {
        private final List<Particle> particles = new ArrayList<>();

        /** Spawn a burst of particles at (cx, cy) with the brick's colour */
        public void burst(int cx, int cy, Color c, int count) {
            for (int i = 0; i < count; i++)
                particles.add(new Particle(cx, cy, c));
        }

        public void updateAll() {
            Iterator<Particle> it = particles.iterator();
            while (it.hasNext()) {
                Particle p = it.next();
                p.update();
                if (p.isDead()) it.remove();
            }
        }

        public void drawAll(Graphics2D g2) {
            g2.setRenderingHint(RenderingHints.KEY_ANTIALIASING,
                                RenderingHints.VALUE_ANTIALIAS_ON);
            for (Particle p : particles) p.draw(g2);
        }
    }
}
