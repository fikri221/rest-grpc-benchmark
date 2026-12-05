package com.project.rest_grpc_benchmark.service;

import com.project.rest_grpc_benchmark.dto.ProductResponse;
import com.project.rest_grpc_benchmark.entity.Product;
import com.project.rest_grpc_benchmark.repository.ProductRepository;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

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

        return toDto(product);
    }

    @Transactional(readOnly = true)
    public List<ProductResponse> listProducts(int limit) {
        int safeLimit = Math.max(1, Math.min(limit, 1000));
        return productRepository.findAll(PageRequest.of(0, safeLimit, Sort.by("id")))
                .stream()
                .map(this::toDto)
                .toList();
    }

    private ProductResponse toDto(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getCategory(),
                product.getPrice().stripTrailingZeros(),
                product.getStock()
        );
    }
}
