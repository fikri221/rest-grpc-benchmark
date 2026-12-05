package com.project.rest_grpc_benchmark.grpc;

import com.project.rest_grpc_benchmark.service.ProductService;
import com.project.rest_grpc_benchmark.proto.ListProductsRequest;
import com.project.rest_grpc_benchmark.proto.ProductListResponse;
import com.project.rest_grpc_benchmark.proto.ProductServiceGrpc;
import com.project.rest_grpc_benchmark.proto.ProductRequest;
import com.project.rest_grpc_benchmark.proto.ProductResponse;
import io.grpc.Status;
import io.grpc.stub.StreamObserver;
import org.springframework.stereotype.Service;

@Service
public class ProductGrpcService extends ProductServiceGrpc.ProductServiceImplBase {
    private final ProductService productService;

    public ProductGrpcService(ProductService productService) {
        this.productService = productService;
    }

    @Override
    public void getProduct(
            ProductRequest request,
            StreamObserver<ProductResponse> responseObserver) {
        try {
            var product = productService.getProduct(request.getId());
            responseObserver.onNext(toProto(product));
            responseObserver.onCompleted();
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException()
            );
        }
    }

    @Override
    public void listProducts(
            ListProductsRequest request,
            StreamObserver<ProductListResponse> responseObserver) {
        int limit = request.getLimit() > 0 ? request.getLimit() : 500;
        var products = productService.listProducts(limit);

        ProductListResponse.Builder builder = ProductListResponse.newBuilder();
        for (var product : products) {
            builder.addProducts(toProto(product));
        }

        responseObserver.onNext(builder.build());
        responseObserver.onCompleted();
    }

    private ProductResponse toProto(com.project.rest_grpc_benchmark.dto.ProductResponse product) {
        return ProductResponse.newBuilder()
                .setId(product.id())
                .setName(product.name())
                .setCategory(product.category())
                .setPrice(product.price().toPlainString())
                .setStock(product.stock())
                .build();
    }
}
