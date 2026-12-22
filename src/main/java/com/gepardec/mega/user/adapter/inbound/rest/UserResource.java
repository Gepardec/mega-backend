package com.gepardec.mega.user.adapter.inbound.rest;

import com.gepardec.mega.generated.api.UserApi;
import com.gepardec.mega.generated.model.ActiveUserDto;
import com.gepardec.mega.generated.model.UpdateReleaseDateEntryDto;
import com.gepardec.mega.generated.model.UpdateReleaseDatesRequestDto;
import com.gepardec.mega.generated.model.UserDto;
import com.gepardec.mega.shared.adapter.inbound.rest.DomainProblemMapper;
import com.gepardec.mega.shared.application.security.AuthenticatedActorContext;
import com.gepardec.mega.shared.application.security.MegaRolesAllowed;
import com.gepardec.mega.shared.domain.error.ErrorCode;
import com.gepardec.mega.shared.domain.model.Role;
import com.gepardec.mega.shared.domain.model.ZepUsername;
import com.gepardec.mega.user.application.port.inbound.GetActiveUsersUseCase;
import com.gepardec.mega.user.application.port.inbound.GetOwnLeadersQuery;
import com.gepardec.mega.user.application.port.inbound.GetOwnLeadersUseCase;
import com.gepardec.mega.user.application.port.inbound.InternalRateUpdate;
import com.gepardec.mega.user.application.port.inbound.ReleaseDateUpdate;
import com.gepardec.mega.user.application.port.inbound.UpdateInternalRatesCommand;
import com.gepardec.mega.user.application.port.inbound.UpdateInternalRatesUseCase;
import com.gepardec.mega.user.application.port.inbound.UpdateReleaseDatesCommand;
import com.gepardec.mega.user.application.port.inbound.UpdateReleaseDatesUseCase;
import com.gepardec.mega.user.domain.error.UnknownUsersException;
import com.gepardec.mega.user.domain.model.HourlyRate;
import com.gepardec.mega.user.domain.model.Leaders;
import com.gepardec.mega.user.domain.model.User;
import io.quarkiverse.httpproblem.HttpProblem;
import io.quarkus.security.Authenticated;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import jakarta.ws.rs.core.Response;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Objects;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

@RequestScoped
@Authenticated
public class UserResource implements UserApi {

    private static final int EXPECTED_CSV_COLUMNS = 3;
    private static final String CSV_DELIMITER_REGEX = "[,;]";
    private static final String CSV_COMMENT_PREFIX = "#";
    private static final String TEMPLATE_HEADER = "#ZEPMitarbeiterId,neuerStundensatz,gueltigAb YYYY-MM-DD";
    private static final String TEMPLATE_FILENAME = "hourly_rates_template.csv";

    private final GetActiveUsersUseCase getActiveUsersUseCase;
    private final UpdateInternalRatesUseCase updateInternalRatesUseCase;
    private final UpdateReleaseDatesUseCase updateReleaseDatesUseCase;
    private final GetOwnLeadersUseCase getOwnLeadersUseCase;
    private final AuthenticatedActorContext authenticatedActorContext;
    private final UserRestMapper userRestMapper;

    @Inject
    public UserResource(
            GetActiveUsersUseCase getActiveUsersUseCase,
            UpdateInternalRatesUseCase updateInternalRatesUseCase,
            UpdateReleaseDatesUseCase updateReleaseDatesUseCase,
            GetOwnLeadersUseCase getOwnLeadersUseCase,
            AuthenticatedActorContext authenticatedActorContext,
            UserRestMapper userRestMapper
    ) {
        this.getActiveUsersUseCase = getActiveUsersUseCase;
        this.updateInternalRatesUseCase = updateInternalRatesUseCase;
        this.updateReleaseDatesUseCase = updateReleaseDatesUseCase;
        this.getOwnLeadersUseCase = getOwnLeadersUseCase;
        this.authenticatedActorContext = authenticatedActorContext;
        this.userRestMapper = userRestMapper;
    }

    @Override
    @MegaRolesAllowed(Role.OFFICE_MANAGEMENT)
    public Response getActiveUsers() {
        List<ActiveUserDto> activeUsers = getActiveUsersUseCase.execute().stream()
                .map(userRestMapper::toDto)
                .toList();
        return Response.ok(activeUsers).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getCurrentUser() {
        UserDto currentUser = userRestMapper.toUserDto(authenticatedActorContext.user());
        return Response.ok(currentUser).build();
    }

    @Override
    @MegaRolesAllowed(Role.EMPLOYEE)
    public Response getOwnLeaders() {
        Leaders leaders = getOwnLeadersUseCase.execute(new GetOwnLeadersQuery(authenticatedActorContext.user().email()));
        return Response.ok(userRestMapper.toDto(leaders)).build();
    }

    @Override
    @MegaRolesAllowed(Role.OFFICE_MANAGEMENT)
    public Response getInternalRatesCsvTemplate() {
        List<User> activeUsers = getActiveUsersUseCase.execute().stream()
                .filter(user -> user.zepUsername() != null)
                .sorted(Comparator.comparing(user -> user.zepUsername().value()))
                .toList();

        String today = LocalDate.now().toString();
        String csv = activeUsers.stream()
                .map(employee -> String.format("%s,,%s", employee.zepUsername().value(), today))
                .collect(Collectors.joining("\n", TEMPLATE_HEADER + "\n", "\n"));

        return Response.ok(csv)
                .header("Content-Disposition", "attachment; filename=\"" + TEMPLATE_FILENAME + "\"")
                .build();
    }

    @Override
    @MegaRolesAllowed(Role.OFFICE_MANAGEMENT)
    public Response updateReleaseDates(UpdateReleaseDatesRequestDto updateReleaseDatesRequestDto) {
        List<ReleaseDateUpdate> updates = requestEntries(updateReleaseDatesRequestDto).stream()
                .filter(Objects::nonNull)
                .map(userRestMapper::toReleaseDateUpdate)
                .filter(Objects::nonNull)
                .toList();

        return Response.ok(
                userRestMapper.toDto(updateReleaseDatesUseCase.execute(new UpdateReleaseDatesCommand(updates)))
        ).build();
    }

    @Override
    @MegaRolesAllowed(Role.OFFICE_MANAGEMENT)
    public Response uploadInternalRates(InputStream _fileInputStream) {
        if (_fileInputStream == null) {
            throw uploadProblem(ErrorCode.INTERNAL_RATES_EMPTY_FILE, List.of());
        }

        final List<CsvLine> dataLines;
        try {
            dataLines = readAndFilterCsvLines(_fileInputStream);
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }

        if (dataLines.isEmpty()) {
            throw uploadProblem(ErrorCode.INTERNAL_RATES_EMPTY_FILE, List.of());
        }

        CsvValidationResult validationResult = validateAndMap(dataLines);
        if (!validationResult.errorLines().isEmpty()) {
            throw uploadProblem(ErrorCode.INTERNAL_RATES_BAD_FORMAT, validationResult.errorLines());
        }

        try {
            updateInternalRatesUseCase.execute(
                    new UpdateInternalRatesCommand(
                            validationResult.parsedRows().stream()
                                    .map(ParsedRateRow::update)
                                    .toList()
                    )
            );
        } catch (UnknownUsersException exception) {
            Set<ZepUsername> unknownUsers = exception.unknownUsers();
            List<Integer> lines = validationResult.parsedRows().stream()
                    .filter(parsedLine -> unknownUsers.contains(parsedLine.update().zepUsername()))
                    .map(parsedLine -> parsedLine.csvLine().originalLineNumber())
                    .toList();
            throw uploadProblem(exception.errorCode(), lines);
        }

        return Response.ok().build();
    }

    private List<UpdateReleaseDateEntryDto> requestEntries(UpdateReleaseDatesRequestDto request) {
        if (request == null) {
            return List.of();
        }
        return request.getEntries();
    }

    private List<CsvLine> readAndFilterCsvLines(InputStream fileInputStream) throws IOException {
        AtomicInteger lineNumber = new AtomicInteger(0);
        try (BufferedReader reader = new BufferedReader(new InputStreamReader(fileInputStream, StandardCharsets.UTF_8))) {
            return reader.lines()
                    .map(line -> new CsvLine(lineNumber.incrementAndGet(), line))
                    .filter(csvLine -> csvLine.content() != null)
                    .filter(csvLine -> !csvLine.content().isBlank())
                    .filter(csvLine -> !csvLine.content().startsWith(CSV_COMMENT_PREFIX))
                    .toList();
        }
    }

    private CsvValidationResult validateAndMap(List<CsvLine> dataLines) {
        List<Integer> errors = new ArrayList<>();
        List<ParsedRateRow> parsedRows = new ArrayList<>();

        for (CsvLine csvLine : dataLines) {
            parseRateRow(csvLine)
                    .ifPresentOrElse(
                            parsedRows::add,
                            () -> errors.add(csvLine.originalLineNumber())
                    );
        }

        return new CsvValidationResult(errors, parsedRows);
    }

    private Optional<ParsedRateRow> parseRateRow(CsvLine csvLine) {
        String[] parts = csvLine.content().split(CSV_DELIMITER_REGEX, -1);
        if (parts.length != EXPECTED_CSV_COLUMNS) {
            return Optional.empty();
        }

        String rawUsername = parts[0].trim();
        String rawHourlyRate = parts[1].trim();
        String rawEffectiveFrom = parts[2].trim();
        if (rawUsername.isBlank() || rawHourlyRate.isBlank() || rawEffectiveFrom.isBlank()) {
            return Optional.empty();
        }

        try {
            double hourlyRateValue = Double.parseDouble(rawHourlyRate);
            LocalDate effectiveFrom = LocalDate.parse(rawEffectiveFrom);
            InternalRateUpdate update = new InternalRateUpdate(
                    ZepUsername.of(rawUsername),
                    HourlyRate.of(hourlyRateValue),
                    effectiveFrom
            );
            return Optional.of(new ParsedRateRow(csvLine, update));
        } catch (RuntimeException exception) {
            return Optional.empty();
        }
    }

    private HttpProblem uploadProblem(ErrorCode code, List<Integer> lines) {
        return DomainProblemMapper.problemOf(code)
                .with("lines", lines)
                .build();
    }

    private record CsvLine(int originalLineNumber, String content) {
    }

    private record ParsedRateRow(CsvLine csvLine, InternalRateUpdate update) {
    }

    private record CsvValidationResult(List<Integer> errorLines, List<ParsedRateRow> parsedRows) {
    }
}
