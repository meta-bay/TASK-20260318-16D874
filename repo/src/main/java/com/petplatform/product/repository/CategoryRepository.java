package com.petplatform.product.repository;

import com.petplatform.product.domain.Category;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface CategoryRepository extends JpaRepository<Category, Long> {
    boolean existsByParentIdAndNameIgnoreCase(Long parentId, String name);
    List<Category> findAllByOrderByDepthAscSortOrderAscIdAsc();
    long countByParentId(Long parentId);
}
