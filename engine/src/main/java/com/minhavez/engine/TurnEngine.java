package com.minhavez.engine;

/**
 * The engine's public entry point (SPEC section 5.1).
 *
 * <p>A pure, deterministic, side-effect-free interpreter: given a character state and a chosen
 * system's rule data, it returns the legal, costed, pre-computed turn options. No I/O, no clock, no
 * RNG, no Spring, no DB. Same input always yields the same output.
 */
public interface TurnEngine {

  /**
   * Build the full set of legal, costed turn options for the given context.
   *
   * @param context immutable turn input, never {@code null}
   * @return an immutable turn board
   */
  TurnBoard buildTurnBoard(TurnContext context);

  /**
   * Concentration save DC on taking damage: {@code max(10, floor(damage / 2))} (SPEC section 5.2
   * item 3, test case 5).
   *
   * @param damage damage taken while concentrating, must be non-negative
   * @return the Constitution save DC required to maintain concentration
   */
  int concentrationDc(int damage);
}
