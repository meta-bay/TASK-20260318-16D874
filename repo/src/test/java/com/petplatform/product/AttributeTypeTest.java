package com.petplatform.product;

import com.petplatform.common.exception.ApiBusinessException;
import com.petplatform.product.domain.AttributeType;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

class AttributeTypeTest {

    @Test
    void shouldParseTypeCaseInsensitive() {
        assertThat(AttributeType.parse("enum")).isEqualTo(AttributeType.ENUM);
        assertThat(AttributeType.parse("TEXT")).isEqualTo(AttributeType.TEXT);
    }

    @Test
    void shouldRejectInvalidType() {
        assertThatThrownBy(() -> AttributeType.parse("BAD"))
            .isInstanceOf(ApiBusinessException.class);
    }
}
