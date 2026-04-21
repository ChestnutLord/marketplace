package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.category.CategoryStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    List<Category> findByParentIsNull();

    List<Category> findByParentId(Long parentId);

    Optional<Category> findByIdAndStatus(Long id, CategoryStatus status);

    List<Category> findByParentIsNullAndStatus(CategoryStatus status);

    List<Category> findByParentIdAndStatus(Long parentId, CategoryStatus status);
}
