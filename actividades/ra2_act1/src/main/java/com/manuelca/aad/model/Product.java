package com.manuelca.aad.model;

import lombok.Builder;
import java.math.BigDecimal;

@Builder
public record Product(Integer id, String sku, String name, BigDecimal price) {
}
