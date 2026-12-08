package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.InspectionFinding;

import java.util.List;

public interface InspectionFindingRepository extends IRepository<InspectionFinding, Integer> {
    List<InspectionFinding> findByInspectionId(Integer inspectionId);

    void deleteByInspectionId(Integer inspectionId);
}
