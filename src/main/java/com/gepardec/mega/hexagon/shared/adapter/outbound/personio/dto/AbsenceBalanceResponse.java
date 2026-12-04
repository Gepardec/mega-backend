package com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto;

import com.fasterxml.jackson.annotation.JsonCreator;
import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

import java.math.BigDecimal;

@JsonIgnoreProperties(ignoreUnknown = true)
public class AbsenceBalanceResponse {

    private Integer id;
    private String name;
    private String category;
    private Integer balance;
    private BigDecimal availableBalance;

    @JsonCreator
    public AbsenceBalanceResponse(
            @JsonProperty("id") Integer id,
            @JsonProperty("name") String name,
            @JsonProperty("category") String category,
            @JsonProperty("balance") Integer balance,
            @JsonProperty("available_balance") BigDecimal availableBalance) {
        this.id = id;
        this.name = name;
        this.category = category;
        this.balance = balance;
        this.availableBalance = availableBalance;
    }

    public Integer getId() {
        return id;
    }

    public void setId(Integer id) {
        this.id = id;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category;
    }

    public Integer getBalance() {
        return balance;
    }

    public void setBalance(Integer balance) {
        this.balance = balance;
    }

    public BigDecimal getAvailableBalance() {
        return availableBalance;
    }

    public void setAvailableBalance(BigDecimal availableBalance) {
        this.availableBalance = availableBalance;
    }
}

