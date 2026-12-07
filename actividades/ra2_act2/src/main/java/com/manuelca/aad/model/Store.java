package com.manuelca.aad.model;

import lombok.Builder;

@Builder
public record Store(Integer id, String code, String name, String country, String region) {
}
