package hu.nye.rushhour.model;

/**
 * Tells who, if anybody, owns a {@link Vehicle} as a hero car.
 * <p>
 * Ownership only decides whose winning condition a vehicle belongs to. It does
 * <strong>not</strong> restrict who may push it: the rules let either player
 * slide any vehicle on the board, including the opponent's hero car.
 *
 * @author Denizhan
 */
public enum Owner {

    /** The human player, who moves first and owns hero car A. */
    HUMAN,

    /** The machine opponent, which owns hero car B and plays at random. */
    MACHINE,

    /** A neutral obstacle that belongs to neither player. */
    NONE;

    /**
     * Tells whether this owner is an actual player rather than a neutral marker.
     *
     * @return {@code true} for {@link #HUMAN} and {@link #MACHINE}
     */
    public boolean isPlayer() {
        return this != NONE;
    }

    /**
     * Returns the player who is the opponent of this one.
     *
     * @return the other player
     * @throws IllegalStateException if this owner is {@link #NONE}, which has no opponent
     */
    public Owner opponent() {
        return switch (this) {
            case HUMAN -> MACHINE;
            case MACHINE -> HUMAN;
            case NONE -> throw new IllegalStateException("A neutral obstacle has no opponent.");
        };
    }
}
