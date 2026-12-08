package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.Product;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends IRepository<Product, Integer> {
    Optional<Product> findBySku(String sku);

    List<Product> findAllActive();

    List<Product> search(String query, Boolean activeOnly, String sortBy, boolean ascending);
}
