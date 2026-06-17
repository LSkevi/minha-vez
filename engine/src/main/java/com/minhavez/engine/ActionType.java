package com.minhavez.engine;

/**
 * The action-economy budgets a turn option can draw from (SPEC section 4.1, 6.3).
 *
 * <p>These are the groups the {@link TurnBoard} keys its options by. The set is fixed and
 * exhaustive, so an invalid budget is unrepresentable rather than a string typo.
 */
public enum ActionType {
  ACTION,
  BONUS_ACTION,
  REACTION,
  MOVEMENT,
  FREE
}
