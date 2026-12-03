package com.gepardec.mega.zep.impl;

import com.gepardec.mega.zep.ZepService;
import com.gepardec.mega.zep.ZepSoapProvider;
import de.provantis.zep.InternersatzListeType;
import de.provantis.zep.InternersatzType;
import de.provantis.zep.MitarbeiterType;
import de.provantis.zep.ResponseHeaderType;
import de.provantis.zep.UpdateMitarbeiterRequestType;
import de.provantis.zep.UpdateMitarbeiterResponseType;
import de.provantis.zep.ZepSoapPortType;
import jakarta.enterprise.context.RequestScoped;
import jakarta.inject.Inject;
import org.slf4j.Logger;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;

@RequestScoped
@Soap
class ZepSoapServiceImpl implements ZepService {

    private final Logger logger;

    private final ZepSoapPortType zepSoapPortType;

    private final ZepSoapProvider zepSoapProvider;

    @Inject
    public ZepSoapServiceImpl(final Logger logger,
                              final ZepSoapPortType zepSoapPortType,
                              final ZepSoapProvider zepSoapProvider) {
        this.logger = logger;
        this.zepSoapPortType = zepSoapPortType;
        this.zepSoapProvider = zepSoapProvider;
    }

    @Override
    public void updateEmployeeHourlyRate(final String userId, final Double newRate, final String dateFrom) {
        logger.info("start update hourly rates for employee {}", userId);

        final MitarbeiterType emp = getMitarbeiterType(userId, newRate, dateFrom);

        final UpdateMitarbeiterRequestType umrt = new UpdateMitarbeiterRequestType();
        umrt.setRequestHeader(zepSoapProvider.createRequestHeaderType());
        umrt.setMitarbeiter(emp);

        final UpdateMitarbeiterResponseType updateMitarbeiterResponseType = zepSoapPortType.updateMitarbeiter(umrt);

        String returnCode = Optional.ofNullable(updateMitarbeiterResponseType)
                .flatMap(response -> Optional.ofNullable(response.getResponseHeader()))
                .map(ResponseHeaderType::getReturnCode)
                .orElse(null);

        logger.info("update hourly rates for employee {} finished with code {}", userId, returnCode);
    }

    private MitarbeiterType getMitarbeiterType(String userId, Double newRate, String dateFrom) {
        final InternersatzType newInternalRate = new InternersatzType();
        final List<InternersatzType> internalRates = new ArrayList<>();
        final InternersatzListeType internalRatesList = new InternersatzListeType();
        final MitarbeiterType emp = new MitarbeiterType();

        newInternalRate.setUserId(userId);
        newInternalRate.setSatz(newRate);
        newInternalRate.setStartdatum(dateFrom);
        newInternalRate.setSatztype(1); //we only use hourlyRates --> https://developer.zep.de/en/soap-documentation for more info

        internalRates.add(newInternalRate);
        internalRatesList.setInternersatz(internalRates);

        emp.setUserId(userId);
        emp.setInternersatzListe(internalRatesList);
        return emp;
    }
}
