package com.gepardec.mega.hexagon.user.application;

import com.gepardec.mega.hexagon.shared.domain.model.Email;
import com.gepardec.mega.hexagon.user.application.port.outbound.PersonioEmployeePort;
import com.gepardec.mega.hexagon.user.domain.model.Leaders;
import com.gepardec.mega.hexagon.user.domain.model.PersonioProfile;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetOwnLeadersServiceTest {

    private static final Email EMAIL = Email.of("max.muster@gepardec.com");

    @Mock
    PersonioEmployeePort personioEmployeePort;

    @InjectMocks
    GetOwnLeadersService service;

    @Test
    void getLeaders_whenProfileFound_thenReturnsBothLeads() {
        // Given
        when(personioEmployeePort.findProfileByEmail(EMAIL))
                .thenReturn(Optional.of(new PersonioProfile("Guild Lead", "Project Lead", true)));

        // When
        Leaders result = service.getLeaders(EMAIL);

        // Then
        assertThat(result).isEqualTo(new Leaders("Project Lead", "Guild Lead"));
    }

    @Test
    void getLeaders_whenGuildLeadNotSet_thenGuildLeadIsNull() {
        // Given
        when(personioEmployeePort.findProfileByEmail(EMAIL))
                .thenReturn(Optional.of(new PersonioProfile(null, "Project Lead", false)));

        // When
        Leaders result = service.getLeaders(EMAIL);

        // Then
        assertThat(result).isEqualTo(new Leaders("Project Lead", null));
    }

    @Test
    void getLeaders_whenUnknownToPersonio_thenBothLeadsNull() {
        // Given
        when(personioEmployeePort.findProfileByEmail(EMAIL)).thenReturn(Optional.empty());

        // When
        Leaders result = service.getLeaders(EMAIL);

        // Then
        assertThat(result).isEqualTo(Leaders.none());
    }
}
