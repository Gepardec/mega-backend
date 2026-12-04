package com.gepardec.mega.hexagon.shared.adapter.outbound.personio;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.client.PersonioEmployeesClient;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.AbsenceBalanceResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.AbsenceConstants;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.Attribute;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.BaseResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.EmployeesResponse;
import com.gepardec.mega.hexagon.shared.adapter.outbound.personio.dto.PersonioEmployeeDto;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.domain.model.PersonioId;
import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;
import jakarta.ws.rs.WebApplicationException;
import org.instancio.Instancio;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mapstruct.factory.Mappers;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.instancio.Select.field;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class PersonioEmployeeAdapterTest {

    private static final Email EMAIL = Email.of("max.muster@gepardec.com");
    private static final PersonioId PERSONIO_ID = PersonioId.of(42);

    @Mock
    PersonioEmployeesClient personioEmployeesClient;

    PersonioEmployeeAdapter adapter;

    @BeforeEach
    void setUp() {
        adapter = new PersonioEmployeeAdapter();
        adapter.personioEmployeesClient = personioEmployeesClient;
        adapter.personioProfileMapper = Mappers.getMapper(PersonioProfileMapper.class);
    }

    @Test
    void findProfileByEmail_whenEmployeeFound_thenMapsLeadsAndCreditCard() {
        // Given
        when(personioEmployeesClient.getByEmail(EMAIL.value())).thenReturn(employeeResponse(Instancio.of(PersonioEmployeeDto.class)
                .set(field(PersonioEmployeeDto::guildLead), attribute("Gilde Leitung"))
                .set(field(PersonioEmployeeDto::internalProjectLead), attribute("Projekt Leitung"))
                .set(field(PersonioEmployeeDto::hasCreditCard), attribute("Ja"))
                .create()));

        // When
        Optional<PersonioProfile> result = adapter.findProfileByEmail(EMAIL);

        // Then
        assertThat(result).hasValue(new PersonioProfile("Gilde Leitung", "Projekt Leitung", true));
    }

    @Test
    void findProfileByEmail_whenNoRecord_thenEmpty() {
        // Given
        BaseResponse<List<EmployeesResponse>> response = new BaseResponse<>();
        response.setSuccess(true);
        response.setData(List.of());
        when(personioEmployeesClient.getByEmail(EMAIL.value())).thenReturn(response);

        // When
        Optional<PersonioProfile> result = adapter.findProfileByEmail(EMAIL);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void findProfileByEmail_whenPersonioRespondsNotFound_thenEmpty() {
        // Given
        when(personioEmployeesClient.getByEmail(EMAIL.value())).thenThrow(new WebApplicationException(404));

        // When
        Optional<PersonioProfile> result = adapter.findProfileByEmail(EMAIL);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void findProfileByEmail_whenLeadsBlank_thenLeadsAreNull() {
        // Given
        when(personioEmployeesClient.getByEmail(EMAIL.value())).thenReturn(employeeResponse(Instancio.of(PersonioEmployeeDto.class)
                .set(field(PersonioEmployeeDto::guildLead), attribute("  "))
                .set(field(PersonioEmployeeDto::internalProjectLead), attribute(""))
                .set(field(PersonioEmployeeDto::hasCreditCard), attribute("Nein"))
                .create()));

        // When
        Optional<PersonioProfile> result = adapter.findProfileByEmail(EMAIL);

        // Then
        assertThat(result).hasValue(new PersonioProfile(null, null, false));
    }

    @Test
    void findProfileByEmail_whenCreditCardAttributeMissing_thenNoCreditCard() {
        // Given
        when(personioEmployeesClient.getByEmail(EMAIL.value())).thenReturn(employeeResponse(Instancio.of(PersonioEmployeeDto.class)
                .set(field(PersonioEmployeeDto::guildLead), attribute("Gilde Leitung"))
                .set(field(PersonioEmployeeDto::internalProjectLead), null)
                .set(field(PersonioEmployeeDto::hasCreditCard), null)
                .create()));

        // When
        Optional<PersonioProfile> result = adapter.findProfileByEmail(EMAIL);

        // Then
        assertThat(result).hasValue(new PersonioProfile("Gilde Leitung", null, false));
    }

    @Test
    void findProfileByEmail_whenClientFails_thenEmpty() {
        // Given
        when(personioEmployeesClient.getByEmail(EMAIL.value())).thenThrow(new WebApplicationException(500));

        // When
        Optional<PersonioProfile> result = adapter.findProfileByEmail(EMAIL);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void findAvailableVacationDays_whenFractionalBalanceInResponse_thenKeepsFraction() throws Exception {
        // Given
        String json = """
                {
                  "success": true,
                  "data": [
                    {"id": 104065, "name": "Krankenstand", "category": "offset", "balance": 0, "available_balance": 0},
                    {"id": 104066, "name": "Urlaub", "category": "offset", "balance": 25, "available_balance": 12.5}
                  ]
                }
                """;
        BaseResponse<List<AbsenceBalanceResponse>> response = new ObjectMapper().readValue(json, new TypeReference<>() {
        });
        when(personioEmployeesClient.getAbsenceBalanceForEmployeeById(PERSONIO_ID.value())).thenReturn(response);

        // When
        Optional<BigDecimal> result = adapter.findAvailableVacationDays(PERSONIO_ID);

        // Then
        assertThat(result).hasValueSatisfying(value -> assertThat(value).isEqualByComparingTo("12.5"));
    }

    @Test
    void findAvailableVacationDays_whenNoPaidVacationEntry_thenEmpty() {
        // Given
        when(personioEmployeesClient.getAbsenceBalanceForEmployeeById(PERSONIO_ID.value()))
                .thenReturn(balanceResponse(new AbsenceBalanceResponse(1, "Other", "offset", 0, BigDecimal.TEN)));

        // When
        Optional<BigDecimal> result = adapter.findAvailableVacationDays(PERSONIO_ID);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void findAvailableVacationDays_whenPaidVacationEntryPresent_thenReturnsBalance() {
        // Given
        when(personioEmployeesClient.getAbsenceBalanceForEmployeeById(PERSONIO_ID.value()))
                .thenReturn(balanceResponse(new AbsenceBalanceResponse(AbsenceConstants.PAID_VACATION_ID, "Urlaub", "offset", 25, new BigDecimal("3"))));

        // When
        Optional<BigDecimal> result = adapter.findAvailableVacationDays(PERSONIO_ID);

        // Then
        assertThat(result).hasValue(new BigDecimal("3"));
    }

    @Test
    void findAvailableVacationDays_whenResponseNotSuccessful_thenEmpty() {
        // Given
        BaseResponse<List<AbsenceBalanceResponse>> response = new BaseResponse<>();
        response.setSuccess(false);
        when(personioEmployeesClient.getAbsenceBalanceForEmployeeById(PERSONIO_ID.value())).thenReturn(response);

        // When
        Optional<BigDecimal> result = adapter.findAvailableVacationDays(PERSONIO_ID);

        // Then
        assertThat(result).isEmpty();
    }

    @Test
    void findAvailableVacationDays_whenClientFails_thenEmpty() {
        // Given
        when(personioEmployeesClient.getAbsenceBalanceForEmployeeById(PERSONIO_ID.value()))
                .thenThrow(new WebApplicationException(500));

        // When
        Optional<BigDecimal> result = adapter.findAvailableVacationDays(PERSONIO_ID);

        // Then
        assertThat(result).isEmpty();
    }

    private static Attribute<String> attribute(String value) {
        Attribute<String> attribute = new Attribute<>();
        attribute.setValue(value);
        return attribute;
    }

    private static BaseResponse<List<EmployeesResponse>> employeeResponse(PersonioEmployeeDto dto) {
        EmployeesResponse employeesResponse = new EmployeesResponse();
        employeesResponse.setAttributes(dto);
        BaseResponse<List<EmployeesResponse>> response = new BaseResponse<>();
        response.setSuccess(true);
        response.setData(List.of(employeesResponse));
        return response;
    }

    private static BaseResponse<List<AbsenceBalanceResponse>> balanceResponse(AbsenceBalanceResponse balance) {
        BaseResponse<List<AbsenceBalanceResponse>> response = new BaseResponse<>();
        response.setSuccess(true);
        response.setData(List.of(balance));
        return response;
    }
}
