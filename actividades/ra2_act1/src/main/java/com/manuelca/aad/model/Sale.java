package com.manuelca.aad.model;

import lombok.Builder;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Builder
public record Sale(Integer id, Integer storeId, LocalDateTime saleDate, BigDecimal total) {
}
