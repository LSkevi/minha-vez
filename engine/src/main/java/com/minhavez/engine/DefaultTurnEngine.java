package com.minhavez.engine;

/**
 * Minimal starting implementation of {@link TurnEngine} (SPEC section 5).
 *
 * <p>This is the seed the engine milestones build on (SPEC section 10). It implements the
 * deterministic concentration DC rule and returns an empty board for now: real action-economy,
 * resource, and rider logic land test-first in later milestones. Stateless and side-effect-free.
 */
public final class DefaultTurnEngine implements TurnEngine {

  private static final int MIN_CONCENTRATION_DC = 10;

  @Override
  public TurnBoard buildTurnBoard(TurnContext context) {
    if (context == null) {
      throw new IllegalArgumentException("context must be provided");
    }
    return TurnBoard.empty();
  }

  @Override
  public int concentrationDc(int damage) {
    if (damage < 0) {
      throw new IllegalArgumentException("damage must be non-negative");
    }
    return Math.max(MIN_CONCENTRATION_DC, damage / 2);
  }
}
