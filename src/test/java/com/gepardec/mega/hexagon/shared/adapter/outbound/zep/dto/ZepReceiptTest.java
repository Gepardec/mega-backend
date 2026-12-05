package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;

import static org.assertj.core.api.Assertions.assertThat;

class ZepReceiptTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsAllMappedFieldsAndIgnoresUnknown() throws Exception {
        String json = """
                {
                  "id": 12,
                  "employee_id": "001-duser",
                  "date": "2026-02-10 00:00:00",
                  "amount": 42.5,
                  "receipt_type_id": "Taxi",
                  "payment_method": "Firma",
                  "project_id": 5,
                  "filename": "taxi.pdf",
                  "some_unknown_field": "ignored"
                }
                """;

        ZepReceipt receipt = objectMapper.readValue(json, ZepReceipt.class);

        assertThat(receipt).isEqualTo(new ZepReceipt(12, "001-duser", LocalDate.of(2026, 2, 10), 42.5, "Taxi",
                ZepPaymentMethodType.COMPANY, 5, "taxi.pdf"));
    }

    @Test
    void deserialize_whenPaymentMethodUnknown_thenNull() throws Exception {
        String json = """
                {"id": 12, "payment_method": "bitcoin"}
                """;

        ZepReceipt receipt = objectMapper.readValue(json, ZepReceipt.class);

        assertThat(receipt.paymentMethodType()).isNull();
    }
}
