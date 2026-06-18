package com.minhavez.engine;

/**
 * The six D&D 5e ability scores (SRD 5.1).
 *
 * <p>Used to key {@link AbilityScores} and to say which ability a weapon attack or feature draws
 * on. Fixed and exhaustive so an invalid ability is unrepresentable.
 */
public enum Ability {
  STRENGTH,
  DEXTERITY,
  CONSTITUTION,
  INTELLIGENCE,
  WISDOM,
  CHARISMA
}
