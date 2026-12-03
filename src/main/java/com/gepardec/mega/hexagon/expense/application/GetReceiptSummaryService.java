package com.gepardec.mega.hexagon.expense.application;

import com.gepardec.mega.hexagon.expense.application.port.inbound.GetReceiptSummaryUseCase;
import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseCreditCardPort;
import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseEmployeeSnapshotPort;
import com.gepardec.mega.hexagon.expense.application.port.outbound.ExpenseReceiptZepPort;
import com.gepardec.mega.hexagon.expense.domain.error.ExpenseEmployeeNotFoundException;
import com.gepardec.mega.hexagon.expense.domain.model.ExpenseEmployee;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.hexagon.expense.domain.services.ReceiptSummaryCalculator;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.Objects;

@ApplicationScoped
@Transactional
public class GetReceiptSummaryService implements GetReceiptSummaryUseCase {

    private final ExpenseEmployeeSnapshotPort employeeSnapshotPort;
    private final ExpenseReceiptZepPort receiptPort;
    private final ExpenseCreditCardPort creditCardPort;

    @Inject
    public GetReceiptSummaryService(
            ExpenseEmployeeSnapshotPort employeeSnapshotPort,
            ExpenseReceiptZepPort receiptPort,
            ExpenseCreditCardPort creditCardPort
    ) {
        this.employeeSnapshotPort = employeeSnapshotPort;
        this.receiptPort = receiptPort;
        this.creditCardPort = creditCardPort;
    }

    @Override
    public ReceiptSummary getReceiptSummary(UserId employeeId, YearMonth month) {
        Objects.requireNonNull(employeeId, "employeeId must not be null");
        Objects.requireNonNull(month, "month must not be null");

        ExpenseEmployee employee = employeeSnapshotPort.findActiveById(employeeId, month)
                .filter(found -> found.zepUsername() != null)
                .orElseThrow(() -> new ExpenseEmployeeNotFoundException("employee not found: " + employeeId.value()));

        return ReceiptSummaryCalculator.calculate(
                receiptPort.fetchReceipts(employee.zepUsername(), month),
                creditCardPort.creditCardStatus(employee.email())
        );
    }
}
