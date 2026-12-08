package org.delcom.ifs25003springbootdefectwise.domain.valueobject;

public record DefectCategoryStat(
        Integer categoryId,
        String categoryCode,
        String categoryName,
        long findingCount,
        long affectedUnits
) {
}
