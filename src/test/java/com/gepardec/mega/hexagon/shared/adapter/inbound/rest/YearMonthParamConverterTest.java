package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import jakarta.ws.rs.BadRequestException;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;

import java.time.YearMonth;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class YearMonthParamConverterTest {

    private final YearMonthParamConverter converter = new YearMonthParamConverter();

    @Test
    void fromString_validValue_returnsYearMonth() {
        assertThat(converter.fromString("2023-06")).isEqualTo(YearMonth.of(2023, 6));
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = {"", "   "})
    void fromString_nullOrBlank_returnsNull(String value) {
        assertThat(converter.fromString(value)).isNull();
    }

    @ParameterizedTest
    @ValueSource(strings = {"2026-13", "not-a-month"})
    void fromString_unparsableValue_throwsBadRequest(String value) {
        assertThatThrownBy(() -> converter.fromString(value))
                .isInstanceOf(BadRequestException.class);
    }

    @Test
    void toString_validValue_returnsYearMonthString() {
        assertThat(converter.toString(YearMonth.of(2024, 12))).isEqualTo("2024-12");
    }

    @Test
    void toString_null_returnsNull() {
        assertThat(converter.toString(null)).isNull();
    }

    @Test
    void roundTrip_throughToString_returnsSameYearMonth() {
        YearMonth original = YearMonth.of(2026, 9);

        assertThat(converter.fromString(converter.toString(original))).isEqualTo(original);
    }
}
