package com.project.rest_grpc_benchmark.repository;

import com.project.rest_grpc_benchmark.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ProductRepository extends JpaRepository<Product, Long> {
}
