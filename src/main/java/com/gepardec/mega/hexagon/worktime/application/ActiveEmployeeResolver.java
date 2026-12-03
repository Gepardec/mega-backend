package com.gepardec.mega.hexagon.worktime.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import com.gepardec.mega.hexagon.worktime.domain.error.WorkTimeUserNotFoundException;
import com.gepardec.mega.hexagon.worktime.domain.error.WorkTimeValidationException;

import java.time.YearMonth;
import java.util.Objects;

/**
 * Resolves an employee who is active in the payroll month and has a ZEP username, as the employee summaries need it.
 */
final class ActiveEmployeeResolver {

    private ActiveEmployeeResolver() {
    }

    static User resolve(UserRepository userRepository, UserId employeeId, YearMonth month) {
        Objects.requireNonNull(employeeId, "employeeId must not be null");
        Objects.requireNonNull(month, "month must not be null");

        User employee = userRepository.findById(employeeId)
                .filter(user -> user.isActiveIn(month))
                .orElseThrow(() -> new WorkTimeUserNotFoundException("user not found: " + employeeId.value()));
        if (employee.zepUsername() == null || employee.zepUsername().value().isBlank()) {
            throw new WorkTimeValidationException("zep username missing for user: " + employeeId.value());
        }
        return employee;
    }
}
