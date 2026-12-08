package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.ProductionOrder;

import java.util.List;
import java.util.Optional;

public interface ProductionOrderRepository extends IRepository<ProductionOrder, Integer> {
    Optional<ProductionOrder> findByOrderNumber(String orderNumber);

    List<ProductionOrder> findByProductId(Integer productId);

    long countByProductId(Integer productId);
}
