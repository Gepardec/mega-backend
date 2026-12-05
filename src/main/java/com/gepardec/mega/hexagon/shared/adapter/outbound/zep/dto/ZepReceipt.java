package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.time.LocalDate;

@JsonIgnoreProperties(ignoreUnknown = true)
public record ZepReceipt(
        Integer id,
        @JsonProperty("employee_id") String employeeId,
        @JsonProperty("date") @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss") LocalDate receiptDate,
        @JsonProperty("amount") Double bruttoValue,
        // was an object beforehand and is still one in the zep-documentation but was changed to string -> 10.5.2024
        @JsonProperty("receipt_type_id") String receiptTypeName,
        @JsonProperty("payment_method") @JsonFormat(with = JsonFormat.Feature.READ_UNKNOWN_ENUM_VALUES_AS_NULL) ZepPaymentMethodType paymentMethodType,
        @JsonProperty("project_id") int projectId,
        @JsonProperty("filename") String attachmentFileName
) {
}
