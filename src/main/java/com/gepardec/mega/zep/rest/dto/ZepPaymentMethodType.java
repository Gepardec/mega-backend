package com.gepardec.mega.zep.rest.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum ZepPaymentMethodType {

    @JsonProperty("Firma")
    COMPANY,

    @JsonProperty("privat")
    PRIVATE
}
