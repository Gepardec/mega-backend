package com.gepardec.mega.hexagon.worktime.domain.model;

import java.util.Arrays;
import java.util.Optional;

public enum AbsenceType {
    VACATION("UB"),
    PAID_SICK_LEAVE("KR"),
    HOME_OFFICE("HO"),
    EXTERNAL_TRAINING("EW"),
    MATERNITY_LEAVE("KA"),
    NURSING("PU"),
    COMPENSATORY_TIME_OFF("FA"),
    CONFERENCE("KO"),
    MATERNITY_PROTECTION("MU"),
    FATHER_MONTH("PA"),
    PAID_SPECIAL_LEAVE("SU"),
    NON_PAID_VACATION("UU");

    private final String zepCode;

    AbsenceType(String zepCode) {
        this.zepCode = zepCode;
    }

    /**
     * Whether an approved absence of this type reduces the employee's target hours for that day.
     * Home office, conferences, external trainings and compensatory time off do not.
     */
    public boolean reducesTargetHours() {
        return switch (this) {
            case HOME_OFFICE, CONFERENCE, EXTERNAL_TRAINING, COMPENSATORY_TIME_OFF -> false;
            case VACATION, PAID_SICK_LEAVE, MATERNITY_LEAVE, NURSING, MATERNITY_PROTECTION, FATHER_MONTH,
                 PAID_SPECIAL_LEAVE, NON_PAID_VACATION -> true;
        };
    }

    public static Optional<AbsenceType> fromZepCode(String zepCode) {
        if (zepCode == null || zepCode.isBlank()) {
            return Optional.empty();
        }
        return Arrays.stream(values())
                .filter(type -> type.zepCode.equals(zepCode))
                .findFirst();
    }
}
