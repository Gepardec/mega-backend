package com.gepardec.mega.project.application;

import com.gepardec.mega.project.application.port.inbound.SetLeistungsnachweisEnabledCommand;
import com.gepardec.mega.project.domain.model.Project;
import com.gepardec.mega.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.shared.domain.error.DomainException;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.UserId;
import org.assertj.core.api.ThrowableAssert;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.Mockito.argThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

class SetLeistungsnachweisEnabledServiceTest {

    private static final UserId LEAD_ID = UserId.of(UUID.randomUUID());
    private static final UserId OTHER_USER_ID = UserId.of(UUID.randomUUID());

    private ProjectRepository projectRepository;
    private SetLeistungsnachweisEnabledService service;

    @BeforeEach
    void setUp() {
        projectRepository = mock(ProjectRepository.class);
        service = new SetLeistungsnachweisEnabledService(projectRepository);
    }

    @Test
    void setLeistungsnachweisEnabled_unknownProject_throwsNotFound() {
        ProjectId projectId = ProjectId.generate();
        when(projectRepository.findById(projectId)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> service.execute(new SetLeistungsnachweisEnabledCommand(projectId, LEAD_ID, true)))
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.PROJECT_NOT_FOUND));

        verify(projectRepository, never()).saveAll(anyList());
    }

    @Test
    void setLeistungsnachweisEnabled_nonLeadCoordinator_canToggle() {
        Project project = new Project(ProjectId.generate(), 1, "X", LocalDate.now(), null, true, true, Set.of(LEAD_ID));
        when(projectRepository.findById(project.id())).thenReturn(Optional.of(project));

        Project returned = service.execute(new SetLeistungsnachweisEnabledCommand(project.id(), OTHER_USER_ID, false));

        assertThat(returned.leistungsnachweisEnabled()).isFalse();
        verify(projectRepository).saveAll(argThat(projects -> !projects.getFirst().leistungsnachweisEnabled()));
    }

    @Test
    void setLeistungsnachweisEnabled_enableOnBillableProject_saves() {
        Project project = new Project(ProjectId.generate(), 1, "X", LocalDate.now(), null, true, false, Set.of(LEAD_ID));
        when(projectRepository.findById(project.id())).thenReturn(Optional.of(project));

        Project returned = service.execute(new SetLeistungsnachweisEnabledCommand(project.id(), LEAD_ID, true));

        assertThat(returned.id()).isEqualTo(project.id());
        assertThat(returned.leistungsnachweisEnabled()).isTrue();
        verify(projectRepository).saveAll(argThat(projects -> {
            assertThat(projects.getFirst().leistungsnachweisEnabled()).isTrue();
            return true;
        }));
    }

    @Test
    void setLeistungsnachweisEnabled_enableOnNonBillableProject_throwsWithoutSaving() {
        Project project = new Project(ProjectId.generate(), 1, "X", LocalDate.now(), null, false, false, Set.of(LEAD_ID));
        when(projectRepository.findById(project.id())).thenReturn(Optional.of(project));

        ThrowableAssert.ThrowingCallable throwingCallable = () -> service.execute(new SetLeistungsnachweisEnabledCommand(project.id(), LEAD_ID, true));

        assertThatThrownBy(throwingCallable)
                .isInstanceOfSatisfying(DomainException.class, e -> assertThat(e.errorCode()).isEqualTo(ErrorCode.LEISTUNGSNACHWEIS_NOT_APPLICABLE));

        verify(projectRepository, never()).saveAll(anyList());
    }

    @Test
    void setLeistungsnachweisEnabled_disableOnNonBillableProject_succeeds() {
        Project project = new Project(ProjectId.generate(), 1, "X", LocalDate.now(), null, false, false, Set.of(LEAD_ID));
        when(projectRepository.findById(project.id())).thenReturn(Optional.of(project));

        Project returned = service.execute(new SetLeistungsnachweisEnabledCommand(project.id(), LEAD_ID, false));

        assertThat(returned.id()).isEqualTo(project.id());
        assertThat(returned.leistungsnachweisEnabled()).isFalse();
        verify(projectRepository).saveAll(List.of(project));
    }
}
