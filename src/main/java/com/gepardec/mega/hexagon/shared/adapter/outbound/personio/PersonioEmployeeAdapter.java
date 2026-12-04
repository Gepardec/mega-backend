package com.gepardec.mega.hexagon.shared.adapter.outbound.personio;

import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.client.PersonioEmployeesClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.AbsenceBalanceResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.AbsenceConstants;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.BaseResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.EmployeesResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.PersonioEmployeeDto;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.PersonioId;
import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.WebApplicationException;
import jakarta.ws.rs.core.Response;
import org.eclipse.microprofile.rest.client.inject.RestClient;

import java.math.BigDecimal;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@ApplicationScoped
public class PersonioEmployeeAdapter implements PersonioEmployeePort {

    @Inject
    @RestClient
    PersonioEmployeesClient personioEmployeesClient;

    @Inject
    PersonioProfileMapper personioProfileMapper;

    @Override
    public Optional<PersonioId> findPersonioIdByEmail(Email email) {
        return findEmployeeByEmail(email.value())
                .flatMap(dto -> dto.id() == null ? Optional.empty() : Optional.of(PersonioId.of(dto.id().getValue())));
    }

    @Override
    public Optional<PersonioProfile> findProfileByEmail(Email email) {
        return findEmployeeByEmail(email.value())
                .map(personioProfileMapper::toProfile);
    }

    @Override
    public Optional<BigDecimal> findAvailableVacationDays(PersonioId personioId) {
        Log.debugf("Loading absence balance from Personio for employee %d", personioId.value());
        try {
            BaseResponse<List<AbsenceBalanceResponse>> response =
                    personioEmployeesClient.getAbsenceBalanceForEmployeeById(personioId.value());
            if (response == null || !response.isSuccess() || response.getData() == null) {
                Log.warnf("Personio absence balance request for employee %d was not successful", personioId.value());
                return Optional.empty();
            }

            return response.getData().stream()
                    .filter(Objects::nonNull)
                    .filter(balance -> Objects.equals(balance.getId(), AbsenceConstants.PAID_VACATION_ID))
                    .findFirst()
                    .map(AbsenceBalanceResponse::getAvailableBalance);
        } catch (RuntimeException e) {
            Log.warnf(e, "Personio absence balance request for employee %d failed", personioId.value());
            return Optional.empty();
        }
    }

    private Optional<PersonioEmployeeDto> findEmployeeByEmail(String email) {
        Log.debug("Loading employee from Personio by email");
        try {
            BaseResponse<List<EmployeesResponse>> response = personioEmployeesClient.getByEmail(email);
            if (response == null || !response.isSuccess()) {
                Log.warn("Personio employee request was not successful");
                return Optional.empty();
            }
            if (response.getData() == null || response.getData().size() != 1) {
                return Optional.empty();
            }

            PersonioEmployeeDto dto = response.getData().getFirst().getAttributes();
            return Optional.ofNullable(dto);
        } catch (WebApplicationException e) {
            if (e.getResponse().getStatus() == Response.Status.NOT_FOUND.getStatusCode()) {
                Log.debug("No Personio employee found for email");
                return Optional.empty();
            }
            Log.warn("Personio employee request failed", e);
            return Optional.empty();
        } catch (RuntimeException e) {
            Log.warn("Personio employee request failed", e);
            return Optional.empty();
        }
    }
}
