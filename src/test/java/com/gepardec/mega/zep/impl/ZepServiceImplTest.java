package com.gepardec.mega.zep.impl;

import com.gepardec.mega.zep.ZepSoapProvider;
import de.provantis.zep.MitarbeiterType;
import de.provantis.zep.UpdateMitarbeiterRequestType;
import de.provantis.zep.ZepSoapPortType;
import io.quarkus.test.InjectMock;
import io.quarkus.test.junit.QuarkusTest;
import jakarta.inject.Inject;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.mockito.Mockito;
import org.slf4j.Logger;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

@QuarkusTest
class ZepServiceImplTest {

    ZepSoapPortType zepSoapPortType;

    @InjectMock
    ZepSoapProvider zepSoapProvider;

    @Inject
    Logger logger;

    ZepSoapServiceImpl zepService;

    @BeforeEach
    void setUp() {
        zepSoapPortType = mock(ZepSoapPortType.class);
        zepService = new ZepSoapServiceImpl(logger, zepSoapPortType, zepSoapProvider);
    }

    @Test
    void updateEmployeeHourlyRateTest() {
        Mockito.when(zepSoapPortType.updateMitarbeiter(any(UpdateMitarbeiterRequestType.class)))
                .thenReturn(null);

        zepService.updateEmployeeHourlyRate("102-funger", 12.34D, "2025-01-01");

        ArgumentCaptor<UpdateMitarbeiterRequestType> captor = ArgumentCaptor.forClass(UpdateMitarbeiterRequestType.class);

        verify(zepSoapPortType).updateMitarbeiter(captor.capture());

        MitarbeiterType employee = captor.getValue().getMitarbeiter();

        assertThat(
                employee
                        .getUserId())
                .isEqualTo("102-funger");

        assertThat(
                employee
                        .getInternersatzListe()
                        .getInternersatz()
                        .getFirst()
                        .getSatz())
                .isEqualTo(12.34D);

        assertThat(
                employee
                        .getInternersatzListe()
                        .getInternersatz()
                        .getFirst()
                        .getStartdatum())
                .isEqualTo("2025-01-01");
    }
}
