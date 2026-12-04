package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.dto;

import com.fasterxml.jackson.annotation.JsonProperty;

public enum ZepPaymentMethodType {

    @JsonProperty("Firma")
    COMPANY,

    @JsonProperty("privat")
    PRIVATE
}
