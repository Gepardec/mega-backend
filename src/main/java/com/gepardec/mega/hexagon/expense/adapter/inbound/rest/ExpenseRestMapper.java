package com.gepardec.mega.hexagon.expense.adapter.inbound.rest;

import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.hexagon.generated.model.ExpenseReceiptSummaryDto;
import org.mapstruct.Mapper;
import org.mapstruct.Mapping;
import org.mapstruct.MappingConstants;

@Mapper(componentModel = MappingConstants.ComponentModel.JAKARTA)
public interface ExpenseRestMapper {

    @Mapping(target = "hasCompanyCreditCard", source = "creditCardStatus")
    ExpenseReceiptSummaryDto toDto(ReceiptSummary summary);

    /**
     * The contract reports an unknown credit card status as {@code null}.
     */
    default Boolean toHasCompanyCreditCard(CreditCardStatus status) {
        return switch (status) {
            case HAS_CARD -> true;
            case NO_CARD -> false;
            case UNKNOWN -> null;
        };
    }
}
