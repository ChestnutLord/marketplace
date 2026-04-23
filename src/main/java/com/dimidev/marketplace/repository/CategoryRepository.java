package com.dimidev.marketplace.repository;

import com.dimidev.marketplace.model.category.Category;
import com.dimidev.marketplace.model.category.CategoryStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface CategoryRepository extends JpaRepository<Category, Long> {

    Page<Category> findByParentIsNull(Pageable pageable);

    default List<Category> findByParentIsNull() {
        return findByParentIsNull(Pageable.unpaged()).getContent();
    }

    Page<Category> findByParentId(Long parentId, Pageable pageable);

    List<Category> findByParentId(Long parentId);

    Optional<Category> findByIdAndStatus(Long id, CategoryStatus status);

    Page<Category> findByParentIsNullAndStatus(CategoryStatus status, Pageable pageable);

    Page<Category> findByParentIdAndStatus(Long parentId, CategoryStatus status, Pageable pageable);
}
