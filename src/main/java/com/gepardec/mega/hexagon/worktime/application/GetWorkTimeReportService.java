package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.project.application.port.outbound.ZepProjectPort;
import com.gepardec.mega.hexagon.project.domain.model.Project;
import com.gepardec.mega.hexagon.project.domain.port.outbound.ProjectRepository;
import com.gepardec.mega.hexagon.shared.domain.error.DomainException;
import com.gepardec.mega.hexagon.shared.domain.error.ErrorCode;
import com.gepardec.mega.hexagon.shared.domain.model.Capacity;
import com.gepardec.mega.hexagon.shared.domain.model.ProjectRef;
import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.shared.domain.model.UserRef;
import com.gepardec.mega.hexagon.shared.domain.model.ZepUsername;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.application.port.inbound.GetWorkTimeReportUseCase;
import com.gepardec.mega.hexagon.worktime.application.port.outbound.ZepAttendancePort;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBooking;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeBookings;
import com.gepardec.mega.hexagon.worktime.domain.model.WorkTimeReport;
import io.quarkus.logging.Log;
import io.smallrye.mutiny.Multi;
import io.smallrye.mutiny.Uni;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;
import jakarta.transaction.Transactional;

import java.time.YearMonth;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

@ApplicationScoped
// No transaction: ZEP calls fan out via Mutiny, and a propagated JTA context races with commit.
@Transactional(Transactional.TxType.NEVER)
public class GetWorkTimeReportService implements GetWorkTimeReportUseCase {

    private final ProjectRepository projectRepository;
    private final UserRepository userRepository;
    private final ZepProjectPort zepProjectPort;
    private final ZepAttendancePort zepAttendancePort;

    @Inject
    public GetWorkTimeReportService(
            ProjectRepository projectRepository,
            UserRepository userRepository,
            ZepProjectPort zepProjectPort,
            ZepAttendancePort zepAttendancePort
    ) {
        this.projectRepository = projectRepository;
        this.userRepository = userRepository;
        this.zepProjectPort = zepProjectPort;
        this.zepAttendancePort = zepAttendancePort;
    }

    @Override
    public WorkTimeReport execute(UserId actorId, YearMonth month, Capacity capacity) {
        Optional<WorkTimeScope> scope = switch (capacity) {
            case EMPLOYEE -> Optional.of(employeeScope(actorId, month));
            case CONTROLLING -> controllingScope(actorId, month);
        };
        return scope.map(workTimeScope -> buildReport(workTimeScope, month))
                .orElseGet(() -> WorkTimeReport.empty(month));
    }

    private WorkTimeScope employeeScope(UserId actorId, YearMonth month) {
        UserRef employee = userRepository.findById(actorId)
                .filter(user -> user.isActiveIn(month))
                .map(User::toRef)
                .orElseThrow(() -> new DomainException(ErrorCode.EMPLOYEE_NOT_ACTIVE, "employee %s is not active in %s".formatted(actorId.value(), month)));
        ZepUsername zepUsername = requireZepUsername(employee);

        return new WorkTimeScope(
                Map.of(zepUsername, employee),
                zepId -> projectRepository.findByZepId(zepId)
                        .filter(project -> project.isActiveIn(month))
                        .map(Project::toRef),
                false
        );
    }

    private Optional<WorkTimeScope> controllingScope(UserId actorId, YearMonth month) {
        List<ProjectRef> leadProjects = projectRepository.findAllByLead(actorId).stream()
                .filter(project -> project.isActiveIn(month))
                .map(Project::toRef)
                .toList();
        if (leadProjects.isEmpty()) {
            return Optional.empty();
        }

        Map<Integer, ProjectRef> projectsByZepId = leadProjects.stream()
                .collect(Collectors.toMap(ProjectRef::zepId, Function.identity()));

        Set<ZepUsername> employeeZepUsernames = fetchMemberUsernames(projectsByZepId.keySet(), month)
                .await().indefinitely();
        if (employeeZepUsernames.isEmpty()) {
            return Optional.empty();
        }

        Map<ZepUsername, UserRef> usersByZepUsername = userRepository.findByZepUsernames(employeeZepUsernames)
                .stream()
                .filter(user -> user.isActiveIn(month))
                .map(User::toRef)
                .filter(user -> user.zepUsername() != null)
                .collect(Collectors.toMap(UserRef::zepUsername, Function.identity()));

        // Bookings on non-lead projects are expected here.
        return Optional.of(new WorkTimeScope(usersByZepUsername, zepId -> Optional.ofNullable(projectsByZepId.get(zepId)), true));
    }

    private WorkTimeReport buildReport(WorkTimeScope scope, YearMonth month) {
        Map<ZepUsername, WorkTimeBookings> bookingsByZepUsername =
                fetchBookingsByEmployee(scope.employeesByZepUsername().keySet(), month)
                        .await().indefinitely();

        Map<UserRef, WorkTimeBookings> bookingsByEmployee = bookingsByZepUsername.entrySet().stream()
                .collect(Collectors.toMap(entry -> scope.employeesByZepUsername().get(entry.getKey()), Map.Entry::getValue));

        return WorkTimeReport.assemble(month, bookingsByEmployee, resolveProjects(bookingsByEmployee, scope));
    }

    private Map<Integer, ProjectRef> resolveProjects(Map<UserRef, WorkTimeBookings> bookingsByEmployee, WorkTimeScope scope) {
        Map<Integer, ProjectRef> resolved = new HashMap<>();
        Set<Integer> unresolved = new TreeSet<>();
        bookingsByEmployee.values().stream()
                .flatMap(bookings -> bookings.values().stream())
                .map(WorkTimeBooking::projectZepId)
                .filter(Objects::nonNull)
                .distinct()
                .forEach(zepId -> scope.projects().resolve(zepId)
                        .ifPresentOrElse(project -> resolved.put(zepId, project), () -> unresolved.add(zepId)));
        logUnresolvedProjects(unresolved, scope);
        return resolved;
    }

    private void logUnresolvedProjects(Set<Integer> unresolvedZepIds, WorkTimeScope scope) {
        if (unresolvedZepIds.isEmpty()) {
            return;
        }
        if (scope.unresolvedProjectsExpected()) {
            Log.debugf("Skipping worktime entries for projects outside the scope, zepIds=%s", unresolvedZepIds);
        } else {
            Log.warnf("Skipping worktime entries for unknown projects, zepIds=%s", unresolvedZepIds);
        }
    }

    private Uni<Set<ZepUsername>> fetchMemberUsernames(Collection<Integer> projectZepIds, YearMonth month) {
        return Multi.createFrom().iterable(projectZepIds)
                .onItem().transformToUniAndMerge(projectZepId -> zepProjectPort.fetchMemberUsernamesAsync(projectZepId, month))
                .collect().asList()
                .map(projectMemberships -> projectMemberships.stream()
                        .flatMap(Set::stream)
                        .collect(Collectors.toSet()));
    }

    private Uni<Map<ZepUsername, WorkTimeBookings>> fetchBookingsByEmployee(Collection<ZepUsername> zepUsernames, YearMonth month) {
        return Multi.createFrom().iterable(zepUsernames)
                .onItem().transformToUniAndMerge(zepUsername -> zepAttendancePort.fetchBookingsAsync(zepUsername, month)
                        .map(bookings -> Map.entry(zepUsername, bookings)))
                .collect().asList()
                .map(entries -> entries.stream()
                        .collect(Collectors.toMap(Map.Entry::getKey, Map.Entry::getValue)));
    }

    private ZepUsername requireZepUsername(UserRef user) {
        if (user.zepUsername() == null || user.zepUsername().value().isBlank()) {
            throw new IllegalStateException("zep username missing for user: " + user.id().value());
        }
        return user.zepUsername();
    }
}
