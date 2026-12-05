package com.gepardec.mega.hexagon.shared.adapter.inbound.rest;

import com.gepardec.mega.hexagon.shared.domain.error.DomainException;
import com.gepardec.mega.hexagon.shared.domain.error.ErrorCategory;
import com.gepardec.mega.hexagon.shared.domain.error.ErrorCode;
import io.quarkiverse.httpproblem.HttpProblem;
import io.quarkiverse.httpproblem.postprocessing.PostProcessorsRegistry;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;

@ExtendWith(MockitoExtension.class)
class DomainProblemMapperTest {

    @Mock
    private PostProcessorsRegistry postProcessorsRegistry;

    @ParameterizedTest
    @CsvSource({
            "NOT_FOUND,     404, Not Found",
            "FORBIDDEN,     403, Forbidden",
            "CONFLICT,      409, Conflict",
            "UNPROCESSABLE, 422, Unprocessable Content",
            "INVALID,       400, Bad Request"
    })
    void statusOf_shouldMapCategoryToStatusAndTitle(ErrorCategory category, int status, String title) {
        // When
        HttpProblem problem = DomainProblemMapper.statusOf(category).build();

        // Then
        assertThat(problem.getStatusCode()).isEqualTo(status);
        assertThat(problem.getTitle()).isEqualTo(title);
        assertThat(problem.getType()).isNull();
    }

    @Test
    void toProblem_shouldCarryDetailAndCode() {
        // Given
        DomainProblemMapper mapper = new DomainProblemMapper(postProcessorsRegistry);

        // When
        HttpProblem problem = mapper.toProblem(new DomainException(ErrorCode.FORBIDDEN, "sample failed"));

        // Then
        assertThat(problem.getStatusCode()).isEqualTo(403);
        assertThat(problem.getTitle()).isEqualTo("Forbidden");
        assertThat(problem.getDetail()).isEqualTo("sample failed");
        assertThat(problem.getParameters()).containsEntry("code", "FORBIDDEN");
    }

    @Test
    void toProblem_shouldOmitDetail_whenExceptionHasNoMessage() {
        // Given
        DomainProblemMapper mapper = new DomainProblemMapper(postProcessorsRegistry);

        // When
        HttpProblem problem = mapper.toProblem(new DomainException(ErrorCode.FORBIDDEN, null));

        // Then
        assertThat(problem.getDetail()).isNull();
        assertThat(problem.getParameters()).containsEntry("code", "FORBIDDEN");
    }
}
