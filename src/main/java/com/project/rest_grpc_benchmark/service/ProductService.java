package com.project.rest_grpc_benchmark.service;

import com.project.rest_grpc_benchmark.dto.ProductResponse;
import org.springframework.stereotype.Service;

import java.math.BigDecimal;
import java.util.Map;

@Service
public class ProductService {

    private static final Map<Long, ProductResponse> PRODUCTS = Map.of(
            1L, new ProductResponse(
                    1L, "MacBook Pro M4", "Electronics",
                    new BigDecimal("25000000"), 10
            ),
            2L, new ProductResponse(
                    2L, "Mechanical Keyboard", "Accessories",
                    new BigDecimal("1500000"), 25
            ),
            3L, new ProductResponse(
                    3L, "Gaming Mouse", "Accessories",
                    new BigDecimal("750000"), 50
            )
    );

    public ProductResponse getProduct(Long id) {
        ProductResponse product = PRODUCTS.get(id);

        if (product == null) {
            throw new IllegalArgumentException(
                    "Product not found: " + id
            );
        }

        return product;
    }
}