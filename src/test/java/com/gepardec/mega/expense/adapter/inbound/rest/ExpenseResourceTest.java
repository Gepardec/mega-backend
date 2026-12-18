package com.gepardec.mega.expense.adapter.inbound.rest;

import com.gepardec.mega.expense.application.port.inbound.GetReceiptSummaryQuery;
import com.gepardec.mega.expense.application.port.inbound.GetReceiptSummaryUseCase;
import com.gepardec.mega.expense.domain.model.CreditCardStatus;
import com.gepardec.mega.expense.domain.model.ReceiptSummary;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.UserId;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.YearMonth;
import java.util.Map;
import java.util.Set;

import static io.restassured.RestAssured.given;
import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.equalTo;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@QuarkusTest
@TestSecurity(user = "test")
class ExpenseResourceTest {

    private static final YearMonth MONTH = YearMonth.of(2026, 10);
    private static final UserId EMPLOYEE_ID = UserId.generate();

    @InjectMock
    AuthenticatedActorContext authenticatedActorContext;

    @InjectMock
    GetReceiptSummaryUseCase getReceiptSummaryUseCase;

    @BeforeEach
    void setUp() {
        when(authenticatedActorContext.userId()).thenReturn(EMPLOYEE_ID);
    }

    @Test
    void getReceiptSummary_shouldReturnSummaryForEmployee() {
        allowRoles(Role.EMPLOYEE);
        when(getReceiptSummaryUseCase.execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH)))
                .thenReturn(new ReceiptSummary(3, 2, 1, true, CreditCardStatus.NO_CARD));

        Map<String, Object> body = given()
                .accept(ContentType.JSON)
                .get("/expenses/receipt-summary/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("$");

        assertThat(body).containsOnly(
                Map.entry("totalReceipts", 3),
                Map.entry("privateReceipts", 2),
                Map.entry("companyReceipts", 1),
                Map.entry("hasMissingAttachments", true),
                Map.entry("hasCompanyCreditCard", false));
    }

    @Test
    void getReceiptSummary_shouldReturnNullCreditCardFlagWhenUnknown() {
        allowRoles(Role.EMPLOYEE);
        when(getReceiptSummaryUseCase.execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH)))
                .thenReturn(new ReceiptSummary(1, 1, 0, false, CreditCardStatus.UNKNOWN));

        Map<String, Object> body = given()
                .accept(ContentType.JSON)
                .get("/expenses/receipt-summary/" + MONTH)
                .then()
                .statusCode(200)
                .extract()
                .jsonPath()
                .getMap("$");

        assertThat(body).containsEntry("hasCompanyCreditCard", null).containsEntry("totalReceipts", 1);
    }

    @Test
    void getReceiptSummary_shouldRejectMalformedMonth() {
        allowRoles(Role.EMPLOYEE);

        given().accept(ContentType.JSON).get("/expenses/receipt-summary/not-a-month").then().statusCode(400);

        verifyNoInteractions(getReceiptSummaryUseCase);
    }

    @Test
    @TestSecurity
    void getReceiptSummary_shouldRejectUnauthenticatedRequest() {
        given().accept(ContentType.JSON).get("/expenses/receipt-summary/" + MONTH).then().statusCode(401);

        verifyNoInteractions(getReceiptSummaryUseCase);
    }

    @Test
    void getReceiptSummary_shouldRejectCallerWithoutEmployeeRole() {
        allowRoles(Role.PROJECT_LEAD);

        given().accept(ContentType.JSON).get("/expenses/receipt-summary/" + MONTH).then().statusCode(403);

        verifyNoInteractions(getReceiptSummaryUseCase);
    }

    @Test
    void getReceiptSummary_shouldReturn422WhenEmployeeNotActive() {
        allowRoles(Role.EMPLOYEE);
        doThrow(new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee " + EMPLOYEE_ID.value() + " is not active in 2020-01"))
                .when(getReceiptSummaryUseCase).execute(new GetReceiptSummaryQuery(EMPLOYEE_ID, MONTH));

        given().accept(ContentType.JSON).get("/expenses/receipt-summary/" + MONTH).then().statusCode(422)
                .body("code", equalTo("EMPLOYEE_NOT_ACTIVE"));
    }

    private void allowRoles(Role... roles) {
        when(authenticatedActorContext.roles()).thenReturn(Set.of(roles));
    }
}
