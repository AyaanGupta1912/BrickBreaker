package brickbreaker;

import java.awt.*;

/**
 * Abstract base class for all game objects.
 * Provides position, size, visibility, and collision detection.
 * All game entities (Ball, Paddle, Brick, PowerUp) extend this class.
 */
public abstract class GameObject {
    protected int x, y, width, height;
    protected boolean visible;
    protected Color color;

    public GameObject(int x, int y, int width, int height, Color color) {
        this.x = x;
        this.y = y;
        this.width = width;
        this.height = height;
        this.color = color;
        this.visible = true;
    }

    /** Draw the object onto the provided Graphics context */
    public abstract void draw(Graphics g);

    /** Update the object's state each game tick */
    public void update() {}

    /** Return the axis-aligned bounding box for collision detection */
    public Rectangle getBounds() {
        return new Rectangle(x, y, width, height);
    }

    // ── Getters / Setters ─────────────────────────────────────────────────────
    public int getX()       { return x; }
    public int getY()       { return y; }
    public int getWidth()   { return width; }
    public int getHeight()  { return height; }
    public boolean isVisible() { return visible; }
    public void setVisible(boolean v) { this.visible = v; }
    public Color getColor()  { return color; }
    public void setColor(Color c) { this.color = c; }
}
