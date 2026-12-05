package com.gepardec.mega.user.application;

import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.user.application.port.inbound.GetOwnLeadersUseCase;
import com.gepardec.mega.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.user.domain.model.Leaders;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

@ApplicationScoped
@Transactional(Transactional.TxType.SUPPORTS)
public class GetOwnLeadersService implements GetOwnLeadersUseCase {

    private final PersonioEmployeePort personioEmployeePort;

    @Inject
    public GetOwnLeadersService(PersonioEmployeePort personioEmployeePort) {
        this.personioEmployeePort = personioEmployeePort;
    }

    @Override
    public Leaders execute(Email email) {
        return personioEmployeePort.findProfileByEmail(email)
                .map(Leaders::of)
                .orElseGet(Leaders::none);
    }
}
