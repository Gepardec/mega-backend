package com.gepardec.mega.hexagon.worktime.domain.model;

import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

import static org.assertj.core.api.Assertions.assertThat;

class AbsenceTypeTest {

    @ParameterizedTest
    @EnumSource(value = AbsenceType.class, names = {"HOME_OFFICE", "CONFERENCE", "EXTERNAL_TRAINING", "COMPENSATORY_TIME_OFF"})
    void reducesTargetHours_whenTypeKeepsTarget_thenFalse(AbsenceType type) {
        assertThat(type.reducesTargetHours()).isFalse();
    }

    @ParameterizedTest
    @EnumSource(value = AbsenceType.class, names = {"HOME_OFFICE", "CONFERENCE", "EXTERNAL_TRAINING", "COMPENSATORY_TIME_OFF"},
            mode = EnumSource.Mode.EXCLUDE)
    void reducesTargetHours_whenOtherType_thenTrue(AbsenceType type) {
        assertThat(type.reducesTargetHours()).isTrue();
    }
}
