package com.project.rest_grpc_benchmark.config;

import com.project.rest_grpc_benchmark.entity.Product;
import com.project.rest_grpc_benchmark.repository.ProductRepository;
import org.springframework.boot.CommandLineRunner;
import org.springframework.stereotype.Component;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;

@Component
public class ProductDataSeeder implements CommandLineRunner {

    private static final int TOTAL_PRODUCTS = 1000;
    private final ProductRepository productRepository;

    public ProductDataSeeder(ProductRepository productRepository) {
        this.productRepository = productRepository;
    }

    @Override
    public void run(String... args) {
        if (productRepository.count() > 0) {
            return;
        }

        List<Product> products = new ArrayList<>(TOTAL_PRODUCTS);
        products.add(new Product(1L, "MacBook Pro M4", "Electronics", new BigDecimal("25000000"), 10));
        products.add(new Product(2L, "Mechanical Keyboard", "Accessories", new BigDecimal("1500000"), 25));
        products.add(new Product(3L, "Gaming Mouse", "Accessories", new BigDecimal("750000"), 50));

        String[] categories = {"Electronics", "Accessories", "Audio", "Networking", "Storage"};
        for (long i = 4; i <= TOTAL_PRODUCTS; i++) {
            String category = categories[(int) (i % categories.length)];
            BigDecimal price = BigDecimal.valueOf(100_000L + (i * 10_000L));
            int stock = (int) (5 + (i % 95));
            products.add(new Product(i, "Product " + i, category, price, stock));
        }

        productRepository.saveAll(products);
    }
}
