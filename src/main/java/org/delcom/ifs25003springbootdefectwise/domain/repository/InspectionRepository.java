package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.Inspection;
import org.delcom.ifs25003springbootdefectwise.domain.valueobject.InspectionFilter;

import java.util.List;

public interface InspectionRepository extends IRepository<Inspection, Integer> {
    List<Inspection> findByBatchId(Integer batchId);

    long countByBatchId(Integer batchId);

    List<Inspection> findFiltered(InspectionFilter filter);
}
