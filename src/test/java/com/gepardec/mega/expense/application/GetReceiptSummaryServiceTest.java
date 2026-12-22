package com.gepardec.mega.expense.application;

import com.gepardec.mega.expense.application.port.inbound.GetReceiptSummaryQuery;
import com.gepardec.mega.expense.application.port.outbound.ZepReceiptPort;
import com.gepardec.mega.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.expense.domain.model.PaymentMethod;
import com.gepardec.mega.expense.domain.model.Receipt;
import com.gepardec.mega.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.Email;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.user.domain.model.PersonioProfile;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.time.YearMonth;
import java.util.List;
import java.util.Optional;
import java.util.Set;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.instancio.Select.field;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetReceiptSummaryServiceTest {

    private static final UserId EMPLOYEE_ID = UserId.generate();
    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final Email EMAIL = Email.of("ada@example.com");
    private static final ZepUsername ZEP_USERNAME = ZepUsername.of("ada");

    @Mock
    UserRepository userRepository;

    @Mock
    ZepReceiptPort receiptPort;

    @Mock
    PersonioEmployeePort personioEmployeePort;

    @InjectMocks
    GetReceiptSummaryService service;

    @Test
    void getReceiptSummary_whenEmployeeKnown_thenCombinesReceiptsAndCreditCard() {
        givenEmployee(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null));
        when(receiptPort.fetchReceipts(ZEP_USERNAME, MONTH)).thenReturn(List.of(
                new Receipt(PaymentMethod.PRIVATE, true),
                new Receipt(PaymentMethod.COMPANY, false)));
        when(personioEmployeePort.findProfileByEmail(EMAIL))
                .thenReturn(Optional.of(new PersonioProfile(null, null, true)));

        ReceiptSummary summary = service.execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH));

        assertThat(summary).isEqualTo(new ReceiptSummary(2, 1, 1, true, CreditCardStatus.HAS_CARD));
    }

    @Test
    void getReceiptSummary_whenUnknownToPersonio_thenStatusUnknownAndCountsReported() {
        givenEmployee(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null));
        when(receiptPort.fetchReceipts(ZEP_USERNAME, MONTH)).thenReturn(List.of(new Receipt(PaymentMethod.PRIVATE, true)));
        when(personioEmployeePort.findProfileByEmail(EMAIL)).thenReturn(Optional.empty());

        ReceiptSummary summary = service.execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH));

        assertThat(summary).isEqualTo(new ReceiptSummary(1, 1, 0, false, CreditCardStatus.UNKNOWN));
    }

    @Test
    void getReceiptSummary_whenEmployeeNotActiveInMonth_thenEmployeeNotFound() {
        givenEmployee(new EmploymentPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 9, 30)));

        assertThatThrownBy(() -> service.execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE));
        verifyNoInteractions(receiptPort, personioEmployeePort);
    }

    @Test
    void getReceiptSummary_whenEmployeeUnknown_thenEmployeeNotFound() {
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.EMPLOYEE_NOT_ACTIVE));
        verifyNoInteractions(receiptPort, personioEmployeePort);
    }

    @Test
    void getReceiptSummary_whenActiveEmployeeHasNoZepUsername_thenIllegalState() {
        givenEmployee(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null), null, Set.of(Role.SYSTEM));

        assertThatThrownBy(() -> service.execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH)))
                .isExactlyInstanceOf(IllegalStateException.class)
                .hasMessage("zep username missing for user: " + EMPLOYEE_ID.value());
        verifyNoInteractions(receiptPort, personioEmployeePort);
    }

    private void givenEmployee(EmploymentPeriod employment) {
        givenEmployee(employment, ZEP_USERNAME, Set.of(Role.EMPLOYEE));
    }

    // User only allows a missing zepUsername for system actors, hence the explicit roles
    private void givenEmployee(EmploymentPeriod employment, ZepUsername zepUsername, Set<Role> roles) {
        User employee = Instancio.of(User.class)
                .set(field(User::id), EMPLOYEE_ID)
                .set(field(User::email), EMAIL)
                .set(field(User::zepUsername), zepUsername)
                .set(field(User::roles), roles)
                .set(field(User::employmentPeriods), new EmploymentPeriods(employment))
                .create();
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
    }
}
