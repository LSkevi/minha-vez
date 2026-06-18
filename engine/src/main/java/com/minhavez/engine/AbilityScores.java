package com.minhavez.engine;

import java.util.EnumMap;
import java.util.Map;

/**
 * A character's six ability scores and the modifiers derived from them (SRD 5.1).
 *
 * <p>The modifier is {@code floor((score - 10) / 2)}, the single most-used number in the rules: it
 * feeds attack rolls, damage, save DCs, and skill checks. Immutable; scores are validated to the
 * legal 1..30 range on construction so an illegal sheet cannot reach the engine.
 */
public record AbilityScores(Map<Ability, Integer> scores) {

  private static final int MIN_SCORE = 1;
  private static final int MAX_SCORE = 30;

  public AbilityScores {
    if (scores == null) {
      throw new IllegalArgumentException("scores must be provided");
    }
    for (Ability ability : Ability.values()) {
      Integer value = scores.get(ability);
      if (value == null) {
        throw new IllegalArgumentException("missing score for " + ability);
      }
      if (value < MIN_SCORE || value > MAX_SCORE) {
        throw new IllegalArgumentException(
            ability
                + " score "
                + value
                + " is outside the legal range "
                + MIN_SCORE
                + ".."
                + MAX_SCORE);
      }
    }
    scores = Map.copyOf(scores);
  }

  /** The raw score for an ability. */
  public int score(Ability ability) {
    return scores.get(ability);
  }

  /** The modifier for an ability: {@code floor((score - 10) / 2)}. */
  public int modifier(Ability ability) {
    return Math.floorDiv(score(ability) - 10, 2);
  }

  /** Builder-style factory so callers do not assemble the map by hand. */
  public static Builder builder() {
    return new Builder();
  }

  /** Mutable assembler for {@link AbilityScores}; the built record stays immutable. */
  public static final class Builder {
    private final Map<Ability, Integer> values = new EnumMap<>(Ability.class);

    private Builder() {
      for (Ability ability : Ability.values()) {
        values.put(ability, 10);
      }
    }

    public Builder set(Ability ability, int score) {
      values.put(ability, score);
      return this;
    }

    public AbilityScores build() {
      return new AbilityScores(values);
    }
  }
}
