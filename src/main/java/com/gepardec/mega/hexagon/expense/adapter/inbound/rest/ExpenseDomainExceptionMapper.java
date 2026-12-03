package com.gepardec.mega.hexagon.expense.adapter.inbound.rest;

import com.gepardec.mega.hexagon.expense.domain.error.ExpenseEmployeeNotFoundException;
import com.gepardec.mega.hexagon.expense.domain.error.ExpenseException;
import com.gepardec.mega.hexagon.generated.model.ApiErrorDto;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.ws.rs.core.Response;
import jakarta.ws.rs.ext.ExceptionMapper;
import jakarta.ws.rs.ext.Provider;

@ApplicationScoped
@Provider
public class ExpenseDomainExceptionMapper implements ExceptionMapper<ExpenseException> {

    @Override
    public Response toResponse(ExpenseException exception) {
        Response.Status status = exception instanceof ExpenseEmployeeNotFoundException
                ? Response.Status.NOT_FOUND
                : Response.Status.BAD_REQUEST;

        return Response.status(status)
                .entity(new ApiErrorDto().message(exception.getMessage()))
                .build();
    }
}
