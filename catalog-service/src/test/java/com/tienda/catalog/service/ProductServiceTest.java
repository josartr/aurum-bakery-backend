package com.tienda.catalog.service;

import com.tienda.catalog.dto.ProductDtos.ProductRequest;
import com.tienda.catalog.dto.ProductDtos.ProductResponse;
import com.tienda.catalog.entity.Product;
import com.tienda.catalog.exception.ResourceNotFoundException;
import com.tienda.catalog.repository.ProductRepository;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

/**
 * Test unitario: se prueba SOLO la lógica del servicio.
 * El repositorio es un "mock" (doble de prueba), así no se necesita base de datos.
 */
@ExtendWith(MockitoExtension.class)
class ProductServiceTest {

    @Mock
    private ProductRepository productRepository;

    @InjectMocks
    private ProductService productService;

    private Product product(Long id, String name, String category) {
        return Product.builder()
                .id(id).name(name).description("desc")
                .price(new BigDecimal("3900")).stock(10)
                .category(category).active(true)
                .build();
    }

    @Test
    void sinCategoria_listaTodosLosActivos() {
        when(productRepository.findAllByActiveTrueOrderByCreatedAtDesc())
                .thenReturn(List.of(product(1L, "Croissant", "Bollería"), product(2L, "Cookies", "Galletas")));

        List<ProductResponse> result = productService.findActiveProducts(null);

        assertThat(result).hasSize(2);
        assertThat(result.get(0).name()).isEqualTo("Croissant");
    }

    @Test
    void conCategoria_usaElFiltroYLimpiaEspacios() {
        when(productRepository.findAllByActiveTrueAndCategoryIgnoreCaseOrderByCreatedAtDesc("Tortas"))
                .thenReturn(List.of(product(3L, "Torta Aurum", "Tortas")));

        List<ProductResponse> result = productService.findActiveProducts("  Tortas ");

        assertThat(result).extracting(ProductResponse::category).containsExactly("Tortas");
    }

    @Test
    void findById_inexistente_lanza404() {
        when(productRepository.findByIdAndActiveTrue(99L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.findById(99L))
                .isInstanceOf(ResourceNotFoundException.class)
                .hasMessageContaining("99");
    }

    @Test
    void create_sinActive_quedaActivoPorDefecto() {
        when(productRepository.save(any(Product.class))).thenAnswer(inv -> {
            Product p = inv.getArgument(0);
            p.setId(10L);
            return p;
        });
        ProductRequest request = new ProductRequest(
                "  Kuchen  ", "Kuchen de nuez", new BigDecimal("12990"), 5, "Tortas", null, null);

        ProductResponse created = productService.create(request);

        assertThat(created.id()).isEqualTo(10L);
        assertThat(created.name()).isEqualTo("Kuchen");
        assertThat(created.active()).isTrue();
    }

    @Test
    void delete_inexistente_noBorraNada() {
        when(productRepository.findById(5L)).thenReturn(Optional.empty());

        assertThatThrownBy(() -> productService.delete(5L)).isInstanceOf(ResourceNotFoundException.class);
        verify(productRepository, never()).delete(any());
    }
}
