package com.minhavez.engine;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

class AbilityScoresTest {

  // SRD 5.1: modifier is floor((score - 10) / 2), including negative scores.
  @ParameterizedTest
  @CsvSource({"1,-5", "8,-1", "9,-1", "10,0", "11,0", "12,1", "15,2", "18,4", "20,5", "30,10"})
  void modifier_isFloorOfScoreMinusTenOverTwo(int score, int expectedModifier) {
    AbilityScores scores = AbilityScores.builder().set(Ability.STRENGTH, score).build();

    assertThat(scores.modifier(Ability.STRENGTH)).isEqualTo(expectedModifier);
  }

  @Test
  void builder_defaultsEveryAbilityToTen() {
    AbilityScores scores = AbilityScores.builder().build();

    for (Ability ability : Ability.values()) {
      assertThat(scores.score(ability)).isEqualTo(10);
      assertThat(scores.modifier(ability)).isZero();
    }
  }

  @Test
  void rejectsScoreOutsideLegalRange() {
    assertThatThrownBy(() -> AbilityScores.builder().set(Ability.DEXTERITY, 31).build())
        .isInstanceOf(IllegalArgumentException.class);
    assertThatThrownBy(() -> AbilityScores.builder().set(Ability.DEXTERITY, 0).build())
        .isInstanceOf(IllegalArgumentException.class);
  }
}
