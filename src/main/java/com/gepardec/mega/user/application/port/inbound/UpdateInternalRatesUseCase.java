package com.gepardec.mega.user.application.port.inbound;

import java.util.List;

public interface UpdateInternalRatesUseCase {

    void execute(List<InternalRateUpdateCommand> commands);
}
