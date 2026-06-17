package com.minhavez.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * First engine test, establishing the TDD pattern (SPEC section 8.1). The engine is pure, so
 * these tests need no Spring context, DB, or network.
 */
class DefaultTurnEngineTest {

  private final TurnEngine engine = new DefaultTurnEngine();

  @Test
  void buildTurnBoard_returnsEmptyBoard_forMinimalContext() {
    TurnContext context = new TurnContext("char-1", "dnd5e");

    TurnBoard board = engine.buildTurnBoard(context);

    assertThat(board.groups()).isEmpty();
    assertThat(board.optionsFor(ActionType.ACTION)).isEmpty();
  }

  @Test
  void buildTurnBoard_rejectsNullContext() {
    assertThatThrownBy(() -> engine.buildTurnBoard(null))
        .isInstanceOf(IllegalArgumentException.class);
  }

  // SPEC section 8.2 test case 5: concentration DC is max(10, floor(damage / 2)).
  @ParameterizedTest
  @CsvSource({"9,10", "23,11", "1,10", "20,10", "22,11"})
  void concentrationDc_isMaxOf10AndHalfDamage(int damage, int expectedDc) {
    assertThat(engine.concentrationDc(damage)).isEqualTo(expectedDc);
  }

  @Test
  void concentrationDc_rejectsNegativeDamage() {
    assertThatThrownBy(() -> engine.concentrationDc(-1))
        .isInstanceOf(IllegalArgumentException.class);
  }
}
