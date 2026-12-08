package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionBatch;

import java.util.List;
import java.util.Optional;

public interface ProductionBatchRepository extends IRepository<ProductionBatch, Integer> {
    Optional<ProductionBatch> findByBatchCode(String batchCode);

    List<ProductionBatch> findByProductionOrderId(Integer productionOrderId);

    long countByProductionOrderId(Integer productionOrderId);
}
