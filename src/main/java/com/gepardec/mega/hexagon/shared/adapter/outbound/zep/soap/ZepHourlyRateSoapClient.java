package com.gepardec.mega.hexagon.shared.adapter.outbound.zep.soap;

import de.provantis.zep.InternersatzListeType;
import de.provantis.zep.InternersatzType;
import de.provantis.zep.MitarbeiterType;
import de.provantis.zep.ResponseHeaderType;
import de.provantis.zep.UpdateMitarbeiterRequestType;
import de.provantis.zep.UpdateMitarbeiterResponseType;
import de.provantis.zep.ZepSoapPortType;
import io.quarkus.logging.Log;
import jakarta.enterprise.context.ApplicationScoped;
import jakarta.inject.Inject;

import java.util.List;
import java.util.Optional;

/**
 * Writes internal hourly rates to ZEP. ZEP's REST API cannot do this, so it goes through SOAP.
 */
@ApplicationScoped
public class ZepHourlyRateSoapClient {

    /** ZEP rate type for hourly rates, see https://developer.zep.de/en/soap-documentation */
    private static final int HOURLY_RATE = 1;

    private final ZepSoapPortType zepSoapPortType;
    private final ZepSoapProvider zepSoapProvider;

    @Inject
    public ZepHourlyRateSoapClient(ZepSoapPortType zepSoapPortType, ZepSoapProvider zepSoapProvider) {
        this.zepSoapPortType = zepSoapPortType;
        this.zepSoapProvider = zepSoapProvider;
    }

    public void updateHourlyRate(String userId, double rate, String fromDate) {
        Log.infof("start update hourly rates for employee %s", userId);

        UpdateMitarbeiterRequestType request = new UpdateMitarbeiterRequestType();
        request.setRequestHeader(zepSoapProvider.createRequestHeaderType());
        request.setMitarbeiter(employeeWithHourlyRate(userId, rate, fromDate));

        UpdateMitarbeiterResponseType response = zepSoapPortType.updateMitarbeiter(request);
        String returnCode = Optional.ofNullable(response)
                .map(UpdateMitarbeiterResponseType::getResponseHeader)
                .map(ResponseHeaderType::getReturnCode)
                .orElse(null);
        Log.infof("update hourly rates for employee %s finished with code %s", userId, returnCode);
    }

    private static MitarbeiterType employeeWithHourlyRate(String userId, double rate, String fromDate) {
        InternersatzType internalRate = new InternersatzType();
        internalRate.setUserId(userId);
        internalRate.setSatz(rate);
        internalRate.setStartdatum(fromDate);
        internalRate.setSatztype(HOURLY_RATE);

        InternersatzListeType internalRates = new InternersatzListeType();
        internalRates.setInternersatz(List.of(internalRate));

        MitarbeiterType employee = new MitarbeiterType();
        employee.setUserId(userId);
        employee.setInternersatzListe(internalRates);
        return employee;
    }
}
