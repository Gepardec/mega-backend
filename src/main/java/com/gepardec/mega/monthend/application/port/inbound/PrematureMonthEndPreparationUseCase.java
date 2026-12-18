package com.gepardec.mega.monthend.application.port.inbound;

public interface PrematureMonthEndPreparationUseCase {

    void execute(PrematureMonthEndPreparationCommand command);
}
