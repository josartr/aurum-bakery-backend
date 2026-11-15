package com.tienda.catalog.repository;

import com.tienda.catalog.entity.Product;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ProductRepository extends JpaRepository<Product, Long> {

    List<Product> findAllByActiveTrueOrderByCreatedAtDesc();

    List<Product> findAllByActiveTrueAndCategoryIgnoreCaseOrderByCreatedAtDesc(String category);

    Optional<Product> findByIdAndActiveTrue(Long id);
}
