package com.gepardec.mega.hexagon.expense.application.port.outbound;

import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.shared.domain.model.Email;

public interface ExpenseCreditCardPort {

    CreditCardStatus creditCardStatus(Email email);
}
