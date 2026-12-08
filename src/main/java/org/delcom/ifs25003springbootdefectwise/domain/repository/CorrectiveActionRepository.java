package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.CorrectiveAction;
import org.delcom.ifs25003springbootdefectwise.domain.enums.CorrectiveActionStatus;

import java.util.List;

public interface CorrectiveActionRepository extends IRepository<CorrectiveAction, Integer> {
    List<CorrectiveAction> findByInspectionId(Integer inspectionId);

    List<CorrectiveAction> findByAssignedTo(Integer userId);

    List<CorrectiveAction> findByStatus(CorrectiveActionStatus status);
}
