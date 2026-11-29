package com.project.rest_grpc_benchmark.controller;

import com.project.rest_grpc_benchmark.dto.ProductResponse;
import com.project.rest_grpc_benchmark.service.ProductService;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/products")
public class ProductController {

    private final ProductService productService;

    public ProductController(ProductService productService) {
        this.productService = productService;
    }

    @GetMapping("/{id}")
    public ProductResponse getProduct(@PathVariable Long id) {
        return productService.getProduct(id);
    }
}
