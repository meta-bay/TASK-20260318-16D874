package com.petplatform.product.service;

import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.product.domain.AttributeType;
import com.petplatform.product.domain.AttributeValue;
import com.petplatform.product.domain.ProductAttribute;
import com.petplatform.product.dto.AttributeDtos.AddAttributeValueRequest;
import com.petplatform.product.dto.AttributeDtos.AttributeResponse;
import com.petplatform.product.dto.AttributeDtos.AttributeValueResponse;
import com.petplatform.product.dto.AttributeDtos.CreateAttributeRequest;
import com.petplatform.product.repository.AttributeValueRepository;
import com.petplatform.product.repository.ProductAttributeRepository;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class AttributeService {

    private final ProductAttributeRepository attributeRepository;
    private final AttributeValueRepository attributeValueRepository;

    public AttributeService(ProductAttributeRepository attributeRepository,
                            AttributeValueRepository attributeValueRepository) {
        this.attributeRepository = attributeRepository;
        this.attributeValueRepository = attributeValueRepository;
    }

    @Transactional(readOnly = true)
    public List<AttributeResponse> list() {
        return attributeRepository.findAllByOrderByIdAsc().stream().map(this::toResponse).toList();
    }

    @Transactional
    public AttributeResponse create(CreateAttributeRequest request) {
        AttributeType type = AttributeType.parse(request.type());
        ProductAttribute attribute = new ProductAttribute();
        attribute.setName(request.name().trim());
        attribute.setType(type.name());
        ProductAttribute saved = attributeRepository.save(attribute);

        if (type == AttributeType.ENUM) {
            if (request.values() == null || request.values().isEmpty()) {
                throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "ENUM attribute requires values");
            }
            request.values().forEach(value -> addValueInternal(saved.getId(), value));
        }
        return toResponse(saved);
    }

    @Transactional
    public AttributeValueResponse addValue(Long attributeId, AddAttributeValueRequest request) {
        ProductAttribute attribute = attributeRepository.findById(attributeId)
            .orElseThrow(() -> new ApiBusinessException(HttpStatus.NOT_FOUND, "Attribute not found"));
        if (!AttributeType.ENUM.name().equals(attribute.getType())) {
            throw new ApiBusinessException(HttpStatus.BAD_REQUEST, "Only ENUM attributes can add values");
        }
        return map(addValueInternal(attributeId, request.value()));
    }

    private AttributeValue addValueInternal(Long attributeId, String valueRaw) {
        String value = valueRaw.trim();
        if (attributeValueRepository.existsByAttributeIdAndValueIgnoreCase(attributeId, value)) {
            throw new ApiBusinessException(HttpStatus.CONFLICT, "Attribute value already exists");
        }
        AttributeValue av = new AttributeValue();
        av.setAttributeId(attributeId);
        av.setValue(value);
        return attributeValueRepository.save(av);
    }

    private AttributeResponse toResponse(ProductAttribute a) {
        List<AttributeValueResponse> values = attributeValueRepository.findByAttributeIdOrderByIdAsc(a.getId())
            .stream().map(this::map).toList();
        return new AttributeResponse(a.getId(), a.getName(), a.getType(), values, a.getCreatedAt());
    }

    private AttributeValueResponse map(AttributeValue value) {
        return new AttributeValueResponse(value.getId(), value.getValue());
    }
}
