package com.tienda.catalog.service;

import com.tienda.catalog.dto.ProductDtos.ProductRequest;
import com.tienda.catalog.dto.ProductDtos.ProductResponse;
import com.tienda.catalog.dto.ProductDtos.SizeResponse;
import com.tienda.catalog.entity.Product;
import com.tienda.catalog.exception.ResourceNotFoundException;
import com.tienda.catalog.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;

    @Transactional(readOnly = true)
    public List<ProductResponse> findActiveProducts(String category) {
        List<Product> products = StringUtils.hasText(category)
                ? productRepository.findAllByActiveTrueAndCategoryIgnoreCaseOrderByCreatedAtDesc(category.trim())
                : productRepository.findAllByActiveTrueOrderByCreatedAtDesc();

        return products.stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductResponse findById(Long id) {
        Product product = productRepository.findByIdAndActiveTrue(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
        return toResponse(product);
    }

    @Transactional
    public ProductResponse create(ProductRequest request) {
        Product product = Product.builder()
                .name(request.name().trim())
                .description(request.description())
                .price(request.price())
                .stock(request.stock())
                .category(request.category().trim())
                .imageUrl(request.imageUrl())
                .active(request.active() != null ? request.active() : Boolean.TRUE)
                .build();

        return toResponse(productRepository.save(product));
    }

    @Transactional
    public ProductResponse update(Long id, ProductRequest request) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));

        existing.setName(request.name().trim());
        existing.setDescription(request.description());
        existing.setPrice(request.price());
        existing.setStock(request.stock());
        existing.setCategory(request.category().trim());
        existing.setImageUrl(request.imageUrl());
        if (request.active() != null) {
            existing.setActive(request.active());
        }

        return toResponse(productRepository.save(existing));
    }

    @Transactional
    public void delete(Long id) {
        Product existing = productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Producto no encontrado con id: " + id));
        productRepository.delete(existing);
    }

    private ProductResponse toResponse(Product product) {
        return new ProductResponse(
                product.getId(),
                product.getName(),
                product.getDescription(),
                product.getPrice(),
                product.getStock(),
                product.getCategory(),
                product.getImageUrl(),
                product.getActive(),
                product.getCreatedAt(),
                product.getSizes() == null
                        ? List.of()
                        : product.getSizes().stream()
                                .map(size -> new SizeResponse(size.getLabel(), size.getPrice()))
                                .toList()
        );
    }
}
