package com.minhavez.engine;

/**
 * Immutable input to the engine (SPEC section 5.1).
 *
 * <p>The full contract carries the character state, resource ledger, prepared spells, action
 * budget, active effects, and the rule-system id. This skeleton starts with the two fields the
 * minimal {@link TurnEngine} needs and grows field by field as the engine milestones land
 * (SPEC section 10). Same input always yields the same output: no I/O, no clock, no RNG.
 *
 * @param characterId identity of the character whose turn is being built
 * @param ruleSystem the rule system to interpret, e.g. {@code "dnd5e"} (abstraction seam,
 *     ADR-0003)
 */
public record TurnContext(String characterId, String ruleSystem) {

  public TurnContext {
    if (characterId == null || characterId.isBlank()) {
      throw new IllegalArgumentException("characterId must be provided");
    }
    if (ruleSystem == null || ruleSystem.isBlank()) {
      throw new IllegalArgumentException("ruleSystem must be provided");
    }
  }
}
