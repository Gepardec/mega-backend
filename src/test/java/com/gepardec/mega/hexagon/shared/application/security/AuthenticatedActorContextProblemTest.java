package com.gepardec.mega.hexagon.shared.application.security;

import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import io.quarkus.test.security.TestSecurity;
import io.quarkus.test.security.oidc.Claim;
import io.quarkus.test.security.oidc.OidcSecurity;
import io.restassured.http.ContentType;
import org.junit.jupiter.api.Test;

import static io.restassured.RestAssured.given;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.hamcrest.Matchers.nullValue;
import static org.mockito.Mockito.when;

/**
 * Resolves the actor through the real {@link AuthenticatedActorContext} to show how a failed resolution
 * reaches the caller.
 */
@QuarkusTest
class AuthenticatedActorContextProblemTest {

    private static final String EMAIL = "duplicate@gepardec.com";

    @InjectMock
    UserRepository userRepository;

    @Test
    @TestSecurity(user = "test")
    @OidcSecurity(claims = @Claim(key = "email", value = EMAIL))
    void roleCheck_shouldReturnServerErrorWithoutCodeOrEmail_whenActorResolutionIsAmbiguous() {
        when(userRepository.findByEmail(Email.of(EMAIL)))
                .thenThrow(new IllegalStateException("user lookup by email is ambiguous (2 users found)"));

        given()
                .accept(ContentType.JSON)
                .get("/projects/settings")
                .then()
                .statusCode(500)
                .contentType("application/problem+json")
                .body("code", nullValue())
                .body("detail", nullValue())
                .body(not(containsString(EMAIL)));
    }
}
