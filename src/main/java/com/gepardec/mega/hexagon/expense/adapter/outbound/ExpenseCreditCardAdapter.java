package com.gepardec.mega.hexagon.expense.adapter.outbound;

import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseCreditCardPort;
import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

@ApplicationScoped
public class ExpenseCreditCardAdapter implements ExpenseCreditCardPort {

    private final PersonioEmployeePort personioEmployeePort;

    @Inject
    public ExpenseCreditCardAdapter(PersonioEmployeePort personioEmployeePort) {
        this.personioEmployeePort = personioEmployeePort;
    }

    @Override
    public CreditCardStatus creditCardStatus(Email email) {
        return personioEmployeePort.findProfileByEmail(email)
                .map(profile -> profile.hasCompanyCreditCard() ? CreditCardStatus.HAS_CARD : CreditCardStatus.NO_CARD)
                .orElse(CreditCardStatus.UNKNOWN);
    }
}
