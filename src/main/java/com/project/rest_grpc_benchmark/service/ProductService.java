package com.project.rest_grpc_benchmark.service;

import com.project.rest_grpc_benchmark.dto.ProductResponse;
import com.project.rest_grpc_benchmark.entity.Product;
import com.project.rest_grpc_benchmark.repository.ProductRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ProductService {

    private final ProductRepository productRepository;

    public ProductService(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Transactional(readOnly = true)
    public ProductResponse getProduct(Long id) {
        Product product = productRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("Product not found: " + id));

        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getPrice().stripTrailingZeros(),
                product.getStock()
        );
    }
}
