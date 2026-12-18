package com.gepardec.mega.project.application.port.inbound;

import com.gepardec.mega.project.domain.model.Project;

public interface SetLeistungsnachweisEnabledUseCase {
    Project execute(SetLeistungsnachweisEnabledCommand command);
}
