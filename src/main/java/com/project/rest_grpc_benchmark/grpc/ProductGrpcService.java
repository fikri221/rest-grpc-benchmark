package com.project.rest_grpc_benchmark.grpc;

import com.project.rest_grpc_benchmark.service.ProductService;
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

            ProductResponse response = ProductResponse.newBuilder()
                    .setId(product.id())
                    .setName(product.name())
                    .setCategory(product.category())
                    .setPrice(product.price().toPlainString())
                    .setStock(product.stock())
                    .build();
            responseObserver.onNext(response);
            responseObserver.onCompleted();
        } catch (IllegalArgumentException e) {
            responseObserver.onError(
                    Status.NOT_FOUND.withDescription(e.getMessage()).asRuntimeException()
            );
        }
    }
}
