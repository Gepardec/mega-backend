package com.gepardec.mega.hexagon.expense.application;

import com.gepardec.mega.hexagon.expense.application.port.inbound.GetReceiptSummaryUseCase;
import com.gepardec.mega.hexagon.expense.application.port.outbound.ZepReceiptPort;
import com.gepardec.mega.hexagon.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.hexagon.expense.domain.services.ReceiptSummaryCalculator;
import com.gepardec.mega.hexagon.shared.domain.error.DomainException;
import com.gepardec.mega.hexagon.shared.domain.error.ErrorCode;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.Objects;

@ApplicationScoped
@Transactional
public class GetReceiptSummaryService implements GetReceiptSummaryUseCase {

    private final UserRepository userRepository;
    private final ZepReceiptPort receiptPort;
    private final PersonioEmployeePort personioEmployeePort;

    @Inject
    public GetReceiptSummaryService(
            UserRepository userRepository,
            ZepReceiptPort receiptPort,
            PersonioEmployeePort personioEmployeePort
    ) {
        this.userRepository = userRepository;
        this.receiptPort = receiptPort;
        this.personioEmployeePort = personioEmployeePort;
    }

    @Override
    public ReceiptSummary execute(UserId employeeId, YearMonth month) {
        Objects.requireNonNull(employeeId, "employeeId must not be null");
        Objects.requireNonNull(month, "month must not be null");

        User employee = userRepository.findById(employeeId)
                .filter(found -> found.isActiveIn(month))
                .orElseThrow(() -> new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee %s is not active in %s".formatted(employeeId.value(), month)));
        if (employee.zepUsername() == null) {
            throw new IllegalStateException("zep username missing for user: " + employeeId.value());
        }

        return ReceiptSummaryCalculator.calculate(
                receiptPort.fetchReceipts(employee.zepUsername(), month),
                CreditCardStatus.of(personioEmployeePort.findProfileByEmail(employee.email()))
        );
    }
}
