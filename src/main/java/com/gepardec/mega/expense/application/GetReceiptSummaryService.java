package com.gepardec.mega.expense.application;

import com.gepardec.mega.expense.application.port.inbound.GetReceiptSummaryQuery;
import com.gepardec.mega.expense.application.port.inbound.GetReceiptSummaryUseCase;
import com.gepardec.mega.expense.application.port.outbound.ZepReceiptPort;
import com.gepardec.mega.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.expense.domain.services.ReceiptSummaryCalculator;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.user.domain.model.User;
import com.gepardec.mega.user.domain.port.outbound.UserRepository;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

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
    public ReceiptSummary execute(GetReceiptSummaryQuery query) {

        User employee = userRepository.findById(query.employeeId())
                .filter(found -> found.isActiveIn(query.month()))
                .orElseThrow(() -> new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee %s is not active in %s".formatted(query.employeeId().value(), query.month())));
        if (employee.zepUsername() == null) {
            throw new IllegalStateException("zep username missing for user: " + query.employeeId().value());
        }

        return ReceiptSummaryCalculator.calculate(
                receiptPort.fetchReceipts(employee.zepUsername(), query.month()),
                CreditCardStatus.of(personioEmployeePort.findProfileByEmail(employee.email()))
        );
    }
}
