package com.gepardec.mega.hexagon.user.application.port.outbound;

import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.domain.model.PersonioId;
import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;

import java.math.BigDecimal;
import java.util.Optional;

public interface PersonioEmployeePort {

    Optional<PersonioId> findPersonioIdByEmail(Email email);

    Optional<PersonioProfile> findProfileByEmail(Email email);

    Optional<BigDecimal> findAvailableVacationDays(PersonioId personioId);
}
