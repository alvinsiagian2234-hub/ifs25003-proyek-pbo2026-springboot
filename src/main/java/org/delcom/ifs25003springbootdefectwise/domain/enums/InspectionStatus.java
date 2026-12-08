package org.delcom.ifs25003springbootdefectwise.domain.enums;

public enum InspectionStatus {
    DRAFT,
    SUBMITTED,
    REVIEWED;

    public boolean isEditable() {
        return this == DRAFT;
    }
}
