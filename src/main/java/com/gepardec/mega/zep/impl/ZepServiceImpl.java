package com.gepardec.mega.zep.impl;

import com.gepardec.mega.zep.ZepService;
import jakarta.enterprise.context.ApplicationScoped;

@ApplicationScoped
public class ZepServiceImpl implements ZepService {

    @Soap
    ZepService zepServiceSoap;

    @Override
    public void updateEmployeeHourlyRate(String userId, Double newRate, String fromDate) {
        zepServiceSoap.updateEmployeeHourlyRate(userId, newRate, fromDate);
    }
}
