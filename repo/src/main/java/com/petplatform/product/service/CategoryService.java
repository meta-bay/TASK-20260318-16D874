package com.petplatform.product.service;

import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.product.domain.Category;
import com.petplatform.product.dto.CategoryDtos.CategoryTreeNode;
import com.petplatform.product.dto.CategoryDtos.CreateCategoryRequest;
import com.petplatform.product.dto.CategoryDtos.UpdateCategoryRequest;
import com.petplatform.product.repository.CategoryRepository;
import com.petplatform.product.repository.SpuRepository;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class CategoryService {

    private final CategoryRepository categoryRepository;
    private final SpuRepository spuRepository;

    public CategoryService(CategoryRepository categoryRepository, SpuRepository spuRepository) {
        this.categoryRepository = categoryRepository;
        this.spuRepository = spuRepository;
    }

    @Transactional(readOnly = true)
    public List<CategoryTreeNode> getTree() {
        List<Category> all = categoryRepository.findAllByOrderByDepthAscSortOrderAscIdAsc();
        Map<Long, CategoryTreeNode> map = new LinkedHashMap<>();
        List<CategoryTreeNode> roots = new ArrayList<>();
        for (Category c : all) {
            map.put(c.getId(), new CategoryTreeNode(c.getId(), c.getName(), (int) c.getDepth(), c.getSortOrder(), c.getCreatedAt()));
        }
        for (Category c : all) {
            CategoryTreeNode node = map.get(c.getId());
            if (c.getParentId() == null) {
                roots.add(node);
            } else {
                CategoryTreeNode parent = map.get(c.getParentId());
                if (parent != null) {
                    parent.getChildren().add(node);
                }
            }
        }
        return roots;
    }

    @Transactional
    public Category create(CreateCategoryRequest request) {
        byte depth = 1;
        if (request.parentId() != null) {
            Category parent = categoryRepository.findById(request.parentId())
                .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Parent category not found"));
            depth = (byte) (parent.getDepth() + 1);
        }
        if (depth > 4) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Category depth cannot exceed 4 levels");
        }
        if (categoryRepository.existsByParentIdAndNameIgnoreCase(request.parentId(), request.name().trim())) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Duplicate name under same parent");
        }
        Category category = new Category();
        category.setParentId(request.parentId());
        category.setName(request.name().trim());
        category.setDepth(depth);
        category.setSortOrder(0);
        return categoryRepository.save(category);
    }

    @Transactional
    public Category update(Long id, UpdateCategoryRequest request) {
        Category category = categoryRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Category not found"));
        category.setName(request.name().trim());
        if (request.sortOrder() != null) {
            category.setSortOrder(request.sortOrder());
        }
        return categoryRepository.save(category);
    }

    @Transactional
    public void delete(Long id) {
        Category category = categoryRepository.findById(id)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Category not found"));
        if (categoryRepository.countByParentId(id) > 0) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Category has children");
        }
        if (spuRepository.countByCategoryId(id) > 0) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Category has assigned products");
        }
        categoryRepository.delete(category);
    }
}
