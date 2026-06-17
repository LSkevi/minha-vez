package com.minhavez.engine;

import java.util.List;
import java.util.Map;

/**
 * Immutable output of the engine: everything the UI renders for a turn (SPEC section 5.1).
 *
 * <p>The frontend is a render-only projection of this structure and contains no rules logic.
 * This skeleton models the option groups; movement summary and rule notes join as the engine
 * milestones land (SPEC section 10).
 *
 * @param groups legal and illegal options grouped by action-economy budget
 */
public record TurnBoard(Map<ActionType, List<ActionOption>> groups) {

  public TurnBoard {
    if (groups == null) {
      throw new IllegalArgumentException("groups must be provided");
    }
    groups = Map.copyOf(groups);
  }

  /** A turn board with no options in any group. */
  public static TurnBoard empty() {
    return new TurnBoard(Map.of());
  }

  /** Options available for the given budget, or an empty list when none. */
  public List<ActionOption> optionsFor(ActionType type) {
    return groups.getOrDefault(type, List.of());
  }
}
