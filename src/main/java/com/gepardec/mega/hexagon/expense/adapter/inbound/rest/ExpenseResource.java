package com.gepardec.mega.hexagon.expense.adapter.inbound.rest;

import com.gepardec.mega.hexagon.expense.application.port.inbound.GetReceiptSummaryUseCase;
import com.gepardec.mega.hexagon.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.hexagon.generated.api.ExpenseApi;
import com.gepardec.mega.hexagon.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.hexagon.shared.application.security.MegaRolesAllowed;
import com.gepardec.mega.hexagon.shared.domain.model.Role;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.BadRequestException;
import jakarta.ws.rs.core.Response;

import java.time.YearMonth;
import java.time.format.DateTimeParseException;

@RequestScoped
@Authenticated
public class ExpenseResource implements ExpenseApi {

    private final GetReceiptSummaryUseCase getReceiptSummaryUseCase;
    private final AuthenticatedActorContext authenticatedActorContext;
    private final ExpenseRestMapper expenseRestMapper;

    @Inject
    public ExpenseResource(
            GetReceiptSummaryUseCase getReceiptSummaryUseCase,
            AuthenticatedActorContext authenticatedActorContext,
            ExpenseRestMapper expenseRestMapper
    ) {
        this.getReceiptSummaryUseCase = getReceiptSummaryUseCase;
        this.authenticatedActorContext = authenticatedActorContext;
        this.expenseRestMapper = expenseRestMapper;
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getReceiptSummary(String payrollMonth) {
        ReceiptSummary summary = getReceiptSummaryUseCase.getReceiptSummary(
                authenticatedActorContext.userId(),
                parsePayrollMonth(payrollMonth)
        );
        return Response.ok(expenseRestMapper.toDto(summary)).build();
    }

    private static YearMonth parsePayrollMonth(String payrollMonth) {
        try {
            return YearMonth.parse(payrollMonth);
        } catch (DateTimeParseException | NullPointerException exception) {
            throw new BadRequestException("invalid payrollMonth format: " + payrollMonth, exception);
        }
    }
}
