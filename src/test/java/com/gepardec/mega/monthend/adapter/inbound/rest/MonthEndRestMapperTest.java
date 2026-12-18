package com.gepardec.mega.monthend.adapter.inbound.rest;

import com.gepardec.mega.generated.model.MonthEndClarificationKindDto;
import com.gepardec.mega.generated.model.MonthEndClarificationStatusDto;
import com.gepardec.mega.generated.model.MonthEndOverviewClarificationEntryDto;
import com.gepardec.mega.generated.model.MonthEndStatusOverviewDto;
import com.gepardec.mega.monthend.domain.model.MonthEndClarification;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationId;
import com.gepardec.mega.monthend.domain.model.MonthEndClarificationKind;
import com.gepardec.mega.monthend.domain.model.MonthEndStatusOverview;
import com.gepardec.mega.monthend.domain.model.MonthEndTask;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskId;
import com.gepardec.mega.monthend.domain.model.MonthEndTaskType;
import com.gepardec.mega.monthend.domain.model.SourceSystem;
import com.gepardec.mega.shared.adapter.inbound.rest.SharedRefRestMapper;
import com.gepardec.mega.shared.application.configuration.ZepConfig;
import com.gepardec.mega.shared.domain.SystemActor;
import com.gepardec.mega.shared.domain.model.Capacity;
import com.gepardec.mega.shared.domain.model.FullName;
import com.gepardec.mega.shared.domain.model.ProjectId;
import com.gepardec.mega.shared.domain.model.ProjectRef;
import com.gepardec.mega.shared.domain.model.UserId;
import com.gepardec.mega.shared.domain.model.UserRef;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.mapstruct.factory.Mappers;

import java.time.Instant;
import java.time.OffsetDateTime;
import java.time.YearMonth;
import java.time.ZoneOffset;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

class MonthEndRestMapperTest {

    private static final String PROJECT_URL_PREFIX = "https://zep.example.test/project/";
    private static final String EMPLOYEE_URL_PREFIX = "https://zep.example.test/employee/";

    private final MonthEndRestMapper mapper = createMapper();

    private final YearMonth month = YearMonth.of(2026, 3);
    private final ProjectId projectId = ProjectId.of(Instancio.create(UUID.class));
    private final String projectName = "Project Mapper";
    private final UserId employeeId = UserId.of(Instancio.create(UUID.class));
    private final String employeeName = "Mapper Employee";
    private final UserId leadId = UserId.of(Instancio.create(UUID.class));
    private final UserId otherUserId = UserId.of(Instancio.create(UUID.class));

    private MonthEndRestMapper createMapper() {
        ZepConfig zepConfig = mock(ZepConfig.class);
        when(zepConfig.buildProjectUrl(anyInt()))
                .thenAnswer(invocation -> PROJECT_URL_PREFIX + invocation.getArgument(0, Integer.class));
        when(zepConfig.buildEmployeeUrl(any(ZepUsername.class)))
                .thenAnswer(invocation -> EMPLOYEE_URL_PREFIX + invocation.getArgument(0, ZepUsername.class).value());
        SharedRefRestMapper sharedMapper = Mappers.getMapper(SharedRefRestMapper.class);
        sharedMapper.setZepConfig(zepConfig);

        return new MonthEndRestMapperImpl(sharedMapper);
    }

    @Test
    void toDto_shouldMapStatusOverviewProjectAndClarificationUserReferences() {
        Instant createdAt = Instant.parse("2026-03-25T10:15:00Z");
        Instant resolvedAt = Instant.parse("2026-03-25T10:30:00Z");
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadId),
                "Please update the proof.",
                createdAt
        ).resolve(leadId, "Handled in review.", resolvedAt);

        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                employeeId,
                month,
                List.of(MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        month,
                        MonthEndTaskType.EMPLOYEE_TIME_CHECK,
                        projectId,
                        employeeId,
                        Set.of(employeeId)
                )),
                List.of(clarification)
        );
        Map<UserId, UserRef> userRefs = Map.of(
                employeeId, employeeRef(),
                leadId, leadRef()
        );

        MonthEndStatusOverviewDto response = mapper.toDto(
                overview,
                Map.of(projectId, projectRef()),
                userRefs,
                employeeId,
                Capacity.EMPLOYEE
        );

        assertThat(response.getMonth()).isEqualTo("2026-03");
        assertThat(response.getTasks()).singleElement().satisfies(entry -> {
            assertThat(entry.getProject().getId()).isEqualTo(projectId.value());
            assertThat(entry.getProject().getName()).isEqualTo(projectName);
            assertThat(entry.getSubjectEmployee()).isNotNull();
            assertThat(entry.getSubjectEmployee().getId()).isEqualTo(employeeId.value());
            assertThat(entry.getSubjectEmployee().getFullName()).isEqualTo(employeeName);
            assertThat(entry.getCanComplete()).isTrue();
        });
        assertThat(response.getClarifications()).singleElement().satisfies(c -> {
            assertThat(c.getProjectId()).isEqualTo(projectId.value());
            assertThat(c.getSubjectEmployee().getId()).isEqualTo(employeeId.value());
            assertThat(c.getSubjectEmployee().getFullName()).isEqualTo(employeeName);
            assertThat(c.getCreatedBy().getId()).isEqualTo(employeeId.value());
            assertThat(c.getCreatedBy().getFullName()).isEqualTo("Mapper Employee");
            assertThat(c.getResolvedBy().getId()).isEqualTo(leadId.value());
            assertThat(c.getResolvedBy().getFullName()).isEqualTo("Mapper Lead");
            assertThat(c.getResolvedAt()).isEqualTo(OffsetDateTime.ofInstant(resolvedAt, ZoneOffset.UTC));
            assertThat(c.getCanResolve()).isFalse();
        });
    }

    @Test
    void toDto_shouldMapStatusOverviewCanCompleteFalseForSubjectOnlyEntry() {
        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                employeeId,
                month,
                List.of(MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        month,
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        projectId,
                        employeeId,
                        Set.of(leadId)
                )),
                List.of()
        );

        MonthEndStatusOverviewDto response = mapper.toDto(
                overview,
                Map.of(projectId, projectRef()),
                Map.of(),
                employeeId,
                Capacity.EMPLOYEE
        );

        assertThat(response.getTasks()).singleElement()
                .satisfies(entry -> assertThat(entry.getCanComplete()).isFalse());
    }

    @Test
    void toDto_shouldMapSelfReviewCanCompleteByCapacity() {
        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                leadId,
                month,
                List.of(MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        month,
                        MonthEndTaskType.PROJECT_LEAD_REVIEW,
                        projectId,
                        leadId,
                        Set.of(leadId)
                )),
                List.of()
        );

        MonthEndStatusOverviewDto employeeView = mapper.toDto(
                overview, Map.of(projectId, projectRef()), Map.of(), leadId, Capacity.EMPLOYEE
        );
        MonthEndStatusOverviewDto leadView = mapper.toDto(
                overview, Map.of(projectId, projectRef()), Map.of(), leadId, Capacity.CONTROLLING
        );

        assertThat(employeeView.getTasks()).singleElement()
                .satisfies(entry -> assertThat(entry.getCanComplete()).isFalse());
        assertThat(leadView.getTasks()).singleElement()
                .satisfies(entry -> assertThat(entry.getCanComplete()).isTrue());
    }

    @Test
    void toDto_shouldOmitStatusOverviewSubjectEmployeeForAbrechnung() {
        MonthEndStatusOverview overview = new MonthEndStatusOverview(
                employeeId,
                month,
                List.of(MonthEndTask.create(
                        MonthEndTaskId.of(Instancio.create(UUID.class)),
                        month,
                        MonthEndTaskType.ABRECHNUNG,
                        projectId,
                        null,
                        Set.of(employeeId)
                )),
                List.of()
        );

        MonthEndStatusOverviewDto response = mapper.toDto(
                overview,
                Map.of(projectId, projectRef()),
                Map.of(),
                employeeId,
                Capacity.CONTROLLING
        );

        assertThat(response.getTasks()).singleElement()
                .satisfies(entry -> {
                    assertThat(entry.getSubjectEmployee()).isNull();
                    assertThat(entry.getCanComplete()).isTrue();
                });
    }

    @Test
    void toClarificationEntry_asCreator_shouldAllowEditDeleteAndResolve() {
        Instant createdAt = Instant.parse("2026-03-25T09:00:00Z");
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadId),
                "Please clarify these hours.",
                createdAt
        );
        Map<UserId, UserRef> userRefs = Map.of(
                employeeId, employeeRef(),
                leadId, leadRef()
        );

        MonthEndOverviewClarificationEntryDto entry = mapper.toClarificationEntry(
                clarification,
                userRefs,
                employeeId
        );

        assertThat(entry.getCanEditText()).isTrue();
        assertThat(entry.getCanDelete()).isTrue();
        assertThat(entry.getCanResolve()).isTrue();
        assertThat(entry.getKind()).isEqualTo(MonthEndClarificationKindDto.CLARIFICATION);
        assertThat(entry.getStatus()).isEqualTo(MonthEndClarificationStatusDto.OPEN);
        assertThat(entry.getCreatedBy().getId()).isEqualTo(employeeId.value());
        assertThat(entry.getSubjectEmployee().getId()).isEqualTo(employeeId.value());
        assertThat(entry.getResolvedBy()).isNull();
        assertThat(entry.getCreatedAt()).isEqualTo(OffsetDateTime.ofInstant(createdAt, ZoneOffset.UTC));
    }

    @Test
    void toClarificationEntry_forInfoNote_shouldMapKindWithoutStatusAndDisableResolve() {
        MonthEndClarification note = MonthEndClarification.create(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                employeeId, SourceSystem.MEGA, null,
                Set.of(leadId),
                "Waiting for feedback.",
                Instant.parse("2026-03-25T09:00:00Z")
        );
        Map<UserId, UserRef> userRefs = Map.of(employeeId, employeeRef(), leadId, leadRef());

        MonthEndOverviewClarificationEntryDto asCreator = mapper.toClarificationEntry(note, userRefs, employeeId);
        MonthEndOverviewClarificationEntryDto asLead = mapper.toClarificationEntry(note, userRefs, leadId);

        assertThat(asCreator.getKind()).isEqualTo(MonthEndClarificationKindDto.INFO);
        assertThat(asCreator.getStatus()).isNull();
        assertThat(asCreator.getCanResolve()).isFalse();
        assertThat(asCreator.getCanEditText()).isTrue();
        assertThat(asCreator.getCanDelete()).isTrue();
        assertThat(asLead.getCanResolve()).isFalse();
        assertThat(asLead.getCanEditText()).isFalse();
        assertThat(asLead.getCanDelete()).isFalse();
    }

    @Test
    void toClarificationEntry_forSystemCreatedClarification_shouldAllowSubjectEmployeeToResolve() {
        MonthEndClarification clarification = MonthEndClarification.createBySystem(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                Set.of(leadId),
                "Auto-confirmed because employee is absent.",
                Instant.parse("2026-03-25T09:00:00Z")
        );

        MonthEndOverviewClarificationEntryDto entry = mapper.toClarificationEntry(
                clarification,
                Map.of(employeeId, employeeRef(), leadId, leadRef(), SystemActor.USER_ID, systemActorRef()),
                employeeId
        );

        assertThat(entry.getKind()).isEqualTo(MonthEndClarificationKindDto.CLARIFICATION);
        assertThat(entry.getCanResolve()).isTrue();
    }

    @Test
    void toClarificationEntry_asEligibleLead_shouldAllowResolveButNotEditOrDelete() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadId),
                "Please clarify these hours.",
                Instant.parse("2026-03-25T09:00:00Z")
        );
        Map<UserId, UserRef> userRefs = Map.of(
                employeeId, employeeRef(),
                leadId, leadRef()
        );

        MonthEndOverviewClarificationEntryDto entry = mapper.toClarificationEntry(
                clarification,
                userRefs,
                leadId
        );

        assertThat(entry.getCanResolve()).isTrue();
        assertThat(entry.getCanEditText()).isFalse();
        assertThat(entry.getCanDelete()).isFalse();
    }

    @Test
    void toClarificationEntry_asNonInvolved_shouldDisableAllPermissions() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadId),
                "Please clarify these hours.",
                Instant.parse("2026-03-25T09:00:00Z")
        );
        Map<UserId, UserRef> userRefs = Map.of(
                employeeId, employeeRef(),
                leadId, leadRef()
        );

        MonthEndOverviewClarificationEntryDto entry = mapper.toClarificationEntry(
                clarification,
                userRefs,
                otherUserId
        );

        assertThat(entry.getCanResolve()).isFalse();
        assertThat(entry.getCanEditText()).isFalse();
        assertThat(entry.getCanDelete()).isFalse();
    }

    @Test
    void toClarificationEntry_whenDone_shouldDisableAllPermissionsForCreator() {
        Instant createdAt = Instant.parse("2026-03-25T09:00:00Z");
        Instant resolvedAt = Instant.parse("2026-03-25T10:00:00Z");
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                employeeId,
                SourceSystem.MEGA,
                MonthEndClarificationKind.CLARIFICATION,
                Set.of(leadId),
                "Please clarify these hours.",
                createdAt
        ).resolve(leadId, "Looks good.", resolvedAt);
        Map<UserId, UserRef> userRefs = Map.of(
                employeeId, employeeRef(),
                leadId, leadRef()
        );

        MonthEndOverviewClarificationEntryDto entry = mapper.toClarificationEntry(
                clarification,
                userRefs,
                employeeId
        );

        assertThat(entry.getCanResolve()).isFalse();
        assertThat(entry.getCanEditText()).isFalse();
        assertThat(entry.getCanDelete()).isFalse();
        assertThat(entry.getResolvedBy().getId()).isEqualTo(leadId.value());
        assertThat(entry.getResolutionNote()).isEqualTo("Looks good.");
        assertThat(entry.getResolvedAt()).isEqualTo(OffsetDateTime.ofInstant(resolvedAt, ZoneOffset.UTC));
    }

    @Test
    void toClarificationEntry_withNullSubjectEmployee_shouldMapSubjectToNull() {
        MonthEndClarification clarification = MonthEndClarification.create(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                null,
                leadId, SourceSystem.MEGA, null,
                Set.of(leadId),
                "General project note.",
                Instant.parse("2026-03-25T09:00:00Z")
        );
        Map<UserId, UserRef> userRefs = Map.of(leadId, leadRef());

        MonthEndOverviewClarificationEntryDto entry = mapper.toClarificationEntry(
                clarification,
                userRefs,
                leadId
        );

        assertThat(entry.getSubjectEmployee()).isNull();
        assertThat(entry.getCreatedBy().getId()).isEqualTo(leadId.value());
    }

    @Test
    void toClarificationEntry_shouldRenderSystemActorFromUserRef() {
        MonthEndClarification clarification = MonthEndClarification.createBySystem(
                MonthEndClarificationId.of(Instancio.create(UUID.class)),
                month,
                projectId,
                employeeId,
                Set.of(leadId),
                "Auto-confirmed because employee is absent.",
                Instant.parse("2026-03-25T09:00:00Z")
        );

        MonthEndOverviewClarificationEntryDto entry = mapper.toClarificationEntry(
                clarification,
                Map.of(employeeId, employeeRef(), leadId, leadRef(), SystemActor.USER_ID, systemActorRef()),
                leadId
        );

        assertThat(entry.getCreatedBy().getId()).isEqualTo(SystemActor.USER_ID.value());
        assertThat(entry.getCreatedBy().getFullName()).isEqualTo("MEGA System");
    }

    private ProjectRef projectRef() {
        return new ProjectRef(projectId, 77, projectName);
    }

    private UserRef employeeRef() {
        return new UserRef(employeeId, FullName.of("Mapper", "Employee"), ZepUsername.of("mapper.employee"));
    }

    private UserRef leadRef() {
        return new UserRef(leadId, FullName.of("Mapper", "Lead"), ZepUsername.of("mapper.lead"));
    }

    private UserRef systemActorRef() {
        return new UserRef(SystemActor.USER_ID, FullName.of("MEGA", "System"), null);
    }
}
