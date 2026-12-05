package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.datatype.jsr310.JavaTimeModule;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;

class ZepReceiptAttachmentTest {

    private final ObjectMapper objectMapper = new ObjectMapper().registerModule(new JavaTimeModule());

    @Test
    void deserialize_readsFileContentsAndIgnoresUnknown() throws Exception {
        String json = """
                {"file_contents": "SGVsbG8=", "some_unknown_field": "ignored"}
                """;

        ZepReceiptAttachment attachment = objectMapper.readValue(json, ZepReceiptAttachment.class);

        assertThat(attachment).isEqualTo(new ZepReceiptAttachment("SGVsbG8="));
    }
}
