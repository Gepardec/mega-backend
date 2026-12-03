package com.gepardec.mega.hexagon.expense.application;

import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseReceiptZepPort;
import com.gepardec.mega.hexagon.expense.domain.error.ExpenseEmployeeNotFoundException;
import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriod;
import com.gepardec.mega.hexagon.user.domain.model.EmploymentPeriods;
import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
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
    ExpenseReceiptZepPort receiptPort;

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

        ReceiptSummary summary = service.getReceiptSummary(EMPLOYEE_ID, MONTH);

        assertThat(summary).isEqualTo(new ReceiptSummary(2, 1, 1, true, CreditCardStatus.HAS_CARD));
    }

    @Test
    void getReceiptSummary_whenUnknownToPersonio_thenStatusUnknownAndCountsReported() {
        givenEmployee(new EmploymentPeriod(LocalDate.of(2020, 1, 1), null));
        when(receiptPort.fetchReceipts(ZEP_USERNAME, MONTH)).thenReturn(List.of(new Receipt(PaymentMethod.PRIVATE, true)));
        when(personioEmployeePort.findProfileByEmail(EMAIL)).thenReturn(Optional.empty());

        ReceiptSummary summary = service.getReceiptSummary(EMPLOYEE_ID, MONTH);

        assertThat(summary).isEqualTo(new ReceiptSummary(1, 1, 0, false, CreditCardStatus.UNKNOWN));
    }

    @Test
    void getReceiptSummary_whenEmployeeNotActiveInMonth_thenEmployeeNotFound() {
        givenEmployee(new EmploymentPeriod(LocalDate.of(2020, 1, 1), LocalDate.of(2026, 9, 30)));

        assertThatThrownBy(() -> service.getReceiptSummary(EMPLOYEE_ID, MONTH))
                .isInstanceOf(ExpenseEmployeeNotFoundException.class);
        verifyNoInteractions(receiptPort, personioEmployeePort);
    }

    @Test
    void getReceiptSummary_whenEmployeeUnknown_thenEmployeeNotFound() {
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getReceiptSummary(EMPLOYEE_ID, MONTH))
                .isInstanceOf(ExpenseEmployeeNotFoundException.class);
        verifyNoInteractions(receiptPort, personioEmployeePort);
    }

    private void givenEmployee(EmploymentPeriod employment) {
        User employee = Instancio.of(User.class)
                .set(field(User::id), EMPLOYEE_ID)
                .set(field(User::email), EMAIL)
                .set(field(User::zepUsername), ZEP_USERNAME)
                .set(field(User::employmentPeriods), new EmploymentPeriods(employment))
                .create();
        when(userRepository.findById(EMPLOYEE_ID)).thenReturn(Optional.of(employee));
    }
}
