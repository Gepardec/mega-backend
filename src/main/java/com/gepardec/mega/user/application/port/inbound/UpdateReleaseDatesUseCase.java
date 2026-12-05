package com.gepardec.mega.user.application.port.inbound;

import java.util.List;

public interface UpdateReleaseDatesUseCase {

    UpdateReleaseDatesResult execute(List<UpdateReleaseDateCommand> commands);
}
