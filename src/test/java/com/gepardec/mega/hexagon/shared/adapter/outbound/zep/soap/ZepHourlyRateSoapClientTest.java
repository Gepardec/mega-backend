package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.soap;

import com.gepardec.mega.hexagon.shared.application.configuration.ZepConfig;
import de.provantis.zep.MitarbeiterType;
import de.provantis.zep.UpdateMitarbeiterRequestType;
import de.provantis.zep.ZepSoapPortType;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatCode;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class ZepHourlyRateSoapClientTest {

    @Mock
    ZepSoapPortType zepSoapPortType;

    @Mock
    ZepConfig zepConfig;

    ZepHourlyRateSoapClient client;

    @BeforeEach
    void setUp() {
        ZepSoapProvider zepSoapProvider = new ZepSoapProvider();
        zepSoapProvider.zepConfig = zepConfig;
        client = new ZepHourlyRateSoapClient(zepSoapPortType, zepSoapProvider);
    }

    @Test
    void updateHourlyRate_sendsTheHourlyRateOfTheEmployeeWithTheAuthToken() {
        when(zepConfig.getAuthorizationToken()).thenReturn("soap-token");

        client.updateHourlyRate("102-funger", 12.34D, "2025-01-01");

        ArgumentCaptor<UpdateMitarbeiterRequestType> captor = ArgumentCaptor.forClass(UpdateMitarbeiterRequestType.class);
        verify(zepSoapPortType).updateMitarbeiter(captor.capture());
        UpdateMitarbeiterRequestType request = captor.getValue();
        assertThat(request.getRequestHeader().getAuthorizationToken()).isEqualTo("soap-token");

        MitarbeiterType employee = request.getMitarbeiter();
        assertThat(employee.getUserId()).isEqualTo("102-funger");
        assertThat(employee.getInternersatzListe().getInternersatz()).singleElement().satisfies(rate -> {
            assertThat(rate.getUserId()).isEqualTo("102-funger");
            assertThat(rate.getSatz()).isEqualTo(12.34D);
            assertThat(rate.getStartdatum()).isEqualTo("2025-01-01");
            assertThat(rate.getSatztype()).isOne();
        });
    }

    @Test
    void updateHourlyRate_whenZepAnswersWithoutResponse_thenCompletes() {
        when(zepSoapPortType.updateMitarbeiter(any())).thenReturn(null);

        assertThatCode(() -> client.updateHourlyRate("102-funger", 12.34D, "2025-01-01")).doesNotThrowAnyException();
    }
}
