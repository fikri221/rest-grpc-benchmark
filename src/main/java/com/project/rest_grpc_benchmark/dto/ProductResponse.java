package com.project.rest_grpc_benchmark.dto;

import java.math.BigDecimal;

public record ProductResponse(
        Long id,
        String name,
        String category,
        BigDecimal price,
        Integer stock
) {}
