package com.gepardec.mega.monthend.application.port.inbound;

import java.time.YearMonth;
import java.util.Objects;

public record GenerateMonthEndTasksCommand(YearMonth month) {

    public GenerateMonthEndTasksCommand {
        Objects.requireNonNull(month, "month must not be null");
    }
}
