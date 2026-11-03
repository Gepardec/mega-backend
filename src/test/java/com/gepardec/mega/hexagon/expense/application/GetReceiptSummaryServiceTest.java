package com.gepardec.mega.hexagon.expense.application;

import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseCreditCardPort;
import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseEmployeeSnapshotPort;
import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseReceiptZepPort;
import com.gepardec.mega.hexagon.expense.domain.error.ExpenseEmployeeNotFoundException;
import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.expense.domain.model.ExpenseEmployee;
import com.gepardec.mega.hexagon.expense.domain.model.PaymentMethod;
import com.gepardec.mega.hexagon.expense.domain.model.Receipt;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.YearMonth;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetReceiptSummaryServiceTest {

    private static final UserId EMPLOYEE_ID = UserId.generate();
    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final ExpenseEmployee EMPLOYEE =
            new ExpenseEmployee(EMPLOYEE_ID, Email.of("ada@example.com"), ZepUsername.of("ada"));

    @Mock
    ExpenseEmployeeSnapshotPort employeeSnapshotPort;

    @Mock
    ExpenseReceiptZepPort receiptPort;

    @Mock
    ExpenseCreditCardPort creditCardPort;

    @InjectMocks
    GetReceiptSummaryService service;

    @Test
    void getReceiptSummary_whenEmployeeKnown_thenCombinesReceiptsAndCreditCard() {
        when(employeeSnapshotPort.findActiveById(EMPLOYEE_ID, MONTH)).thenReturn(Optional.of(EMPLOYEE));
        when(receiptPort.fetchReceipts(EMPLOYEE.zepUsername(), MONTH)).thenReturn(List.of(
                new Receipt(PaymentMethod.PRIVATE, true),
                new Receipt(PaymentMethod.COMPANY, false)));
        when(creditCardPort.creditCardStatus(EMPLOYEE.email())).thenReturn(CreditCardStatus.HAS_CARD);

        ReceiptSummary summary = service.getReceiptSummary(EMPLOYEE_ID, MONTH);

        assertThat(summary).isEqualTo(new ReceiptSummary(2, 1, 1, true, CreditCardStatus.HAS_CARD));
    }

    @Test
    void getReceiptSummary_whenCreditCardUnknown_thenStatusUnknownAndCountsReported() {
        when(employeeSnapshotPort.findActiveById(EMPLOYEE_ID, MONTH)).thenReturn(Optional.of(EMPLOYEE));
        when(receiptPort.fetchReceipts(EMPLOYEE.zepUsername(), MONTH)).thenReturn(List.of(new Receipt(PaymentMethod.PRIVATE, true)));
        when(creditCardPort.creditCardStatus(EMPLOYEE.email())).thenReturn(CreditCardStatus.UNKNOWN);

        ReceiptSummary summary = service.getReceiptSummary(EMPLOYEE_ID, MONTH);

        assertThat(summary).isEqualTo(new ReceiptSummary(1, 1, 0, false, CreditCardStatus.UNKNOWN));
    }

    @Test
    void getReceiptSummary_whenEmployeeNotActiveInMonth_thenEmployeeNotFound() {
        when(employeeSnapshotPort.findActiveById(EMPLOYEE_ID, MONTH)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.getReceiptSummary(EMPLOYEE_ID, MONTH))
                .isInstanceOf(ExpenseEmployeeNotFoundException.class);
        verifyNoInteractions(receiptPort, creditCardPort);
    }
}
