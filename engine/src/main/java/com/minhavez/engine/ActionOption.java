package com.minhavez.engine;

/**
 * A single costed, pre-computed, legality-annotated option the player can choose this turn
 * (SPEC section 5.1, 6.6).
 *
 * <p>This is the engine's output unit. The frontend renders it directly: illegal options are
 * shown greyed with {@link #reason()}. Immutable value object.
 *
 * @param id stable identifier of the underlying feature or spell
 * @param name human-readable label
 * @param legal whether the option may be taken right now
 * @param reason why the option is illegal, or {@code null} when {@link #legal()} is true
 */
public record ActionOption(String id, String name, boolean legal, String reason) {

  /** Convenience factory for a legal option. */
  public static ActionOption legal(String id, String name) {
    return new ActionOption(id, name, true, null);
  }

  /** Convenience factory for an illegal option carrying an auditable reason. */
  public static ActionOption illegal(String id, String name, String reason) {
    return new ActionOption(id, name, false, reason);
  }
}
