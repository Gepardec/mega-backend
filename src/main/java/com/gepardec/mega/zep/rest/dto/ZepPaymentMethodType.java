package com.gepardec.mega.zep.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.util.Optional;
import java.util.stream.Stream;

public enum ZepPaymentMethodType {

    @JsonProperty("Firma")
    COMPANY (0, "Firma"),

    @JsonProperty("privat")
    PRIVATE (1, "privat");

    final int paymentMethodId;
    final String paymentMethodName;

    ZepPaymentMethodType(int paymentMethodId, String paymentMethodName){
        this.paymentMethodId = paymentMethodId;
        this.paymentMethodName = paymentMethodName;
    }

    public int getPaymentMethodId() {
        return paymentMethodId;
    }

    public String getPaymentMethodName() {
        return paymentMethodName;
    }

    public static Optional<ZepPaymentMethodType> getByName(String paymentMethodName) {
        return Stream.of(values()).filter(v -> v.paymentMethodName.equals(paymentMethodName)).findFirst();
    }
}
