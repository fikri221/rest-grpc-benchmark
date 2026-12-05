package com.project.rest_grpc_benchmark.controller;

import com.project.rest_grpc_benchmark.dto.ProductResponse;
import com.project.rest_grpc_benchmark.service.ProductService;
import org.springframework.web.bind.annotation.*;

import java.util.List;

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

    @GetMapping
    public List<ProductResponse> listProducts(@RequestParam(defaultValue = "500") int limit) {
        return productService.listProducts(limit);
    }
}
