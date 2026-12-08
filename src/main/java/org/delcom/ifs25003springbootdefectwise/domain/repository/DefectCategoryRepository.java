package org.delcom.ifs25003springbootdefectwise.domain.repository;

import org.delcom.ifs25003springbootdefectwise.domain.entity.DefectCategory;

import java.util.List;
import java.util.Optional;

public interface DefectCategoryRepository extends IRepository<DefectCategory, Integer> {
    Optional<DefectCategory> findByCode(String code);

    Optional<DefectCategory> findByName(String name);

    List<DefectCategory> findAllActive();

    boolean isUsedInFindings(Integer categoryId);
}
