package brickbreaker;

/**
 * Interface implemented by all objects that participate in collision events.
 * Polymorphic dispatch: the game loop calls onCollision() without caring
 * which subtype it is talking to.
 */
public interface Collidable {
    /**
     * Called when this object is hit by the ball.
     * @param ball  the Ball that caused the collision
     */
    void onCollision(Ball ball);
}
