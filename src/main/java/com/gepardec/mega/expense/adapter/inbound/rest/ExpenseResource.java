package com.gepardec.mega.expense.adapter.inbound.rest;

import com.gepardec.mega.expense.application.port.inbound.GetReceiptSummaryQuery;
import com.gepardec.mega.expense.application.port.inbound.GetReceiptSummaryUseCase;
import com.gepardec.mega.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.generated.api.ExpenseApi;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.shared.application.security.MegaRolesAllowed;
import com.gepardec.mega.shared.domain.model.Role;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;

import java.time.YearMonth;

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
    public Response getReceiptSummary(YearMonth payrollMonth) {
        ReceiptSummary summary = getReceiptSummaryUseCase.execute(
                new GetReceiptSummaryQuery(
                        authenticatedActorContext.userId(),
                        payrollMonth
                )
        );
        return Response.ok(expenseRestMapper.toDto(summary)).build();
    }
}
