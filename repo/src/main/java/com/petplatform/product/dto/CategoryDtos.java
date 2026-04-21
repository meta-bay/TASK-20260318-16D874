package com.petplatform.product.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;

public class CategoryDtos {

    public record CreateCategoryRequest(
        @NotBlank(message = "name is required") String name,
        Long parentId
    ) {}

    public record UpdateCategoryRequest(
        @NotBlank(message = "name is required") String name,
        @Min(value = 0, message = "sortOrder must be >= 0") @Max(value = 100000, message = "sortOrder too large") Integer sortOrder
    ) {}

    public static class CategoryTreeNode {
        private Long id;
        private String name;
        private Integer depth;
        private Integer sortOrder;
        private Instant createdAt;
        private List<CategoryTreeNode> children = new ArrayList<>();

        public CategoryTreeNode(Long id, String name, Integer depth, Integer sortOrder, Instant createdAt) {
            this.id = id;
            this.name = name;
            this.depth = depth;
            this.sortOrder = sortOrder;
            this.createdAt = createdAt;
        }

        public Long getId() { return id; }
        public String getName() { return name; }
        public Integer getDepth() { return depth; }
        public Integer getSortOrder() { return sortOrder; }
        public Instant getCreatedAt() { return createdAt; }
        public List<CategoryTreeNode> getChildren() { return children; }
    }
}
