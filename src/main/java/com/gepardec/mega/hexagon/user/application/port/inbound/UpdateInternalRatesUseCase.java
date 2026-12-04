package com.gepardec.mega.hexagon.user.application.port.inbound;

import java.util.List;

public interface UpdateInternalRatesUseCase {

    void execute(List<InternalRateUpdateCommand> commands);
}
