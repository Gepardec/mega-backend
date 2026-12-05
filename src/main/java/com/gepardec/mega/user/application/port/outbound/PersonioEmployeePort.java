package com.gepardec.mega.user.application.port.outbound;

import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.user.domain.model.PersonioId;
import com.gepardec.mega.user.domain.model.PersonioProfile;

import java.math.BigDecimal;
import java.util.Optional;

public interface PersonioEmployeePort {

    Optional<PersonioId> findPersonioIdByEmail(Email email);

    Optional<PersonioProfile> findProfileByEmail(Email email);

    Optional<BigDecimal> findAvailableVacationDays(PersonioId personioId);
}
