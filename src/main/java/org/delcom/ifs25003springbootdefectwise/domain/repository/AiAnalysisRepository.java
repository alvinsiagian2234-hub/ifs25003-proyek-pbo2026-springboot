package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.AiAnalysis;

import java.util.List;

public interface AiAnalysisRepository extends IRepository<AiAnalysis, Integer> {
    List<AiAnalysis> findByInspectionId(Integer inspectionId);
}
