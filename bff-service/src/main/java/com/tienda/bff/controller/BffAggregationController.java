package com.tienda.bff.controller;

import com.tienda.bff.dto.BffDtos.AdminDashboardResponse;
import com.tienda.bff.dto.BffDtos.CatalogViewResponse;
import com.tienda.bff.service.BffAggregationService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import reactor.core.publisher.Mono;

@RestController
@RequestMapping("/api/v1/bff")
@RequiredArgsConstructor
@Tag(name = "BFF Agregación", description = "Endpoints compuestos para optimizar vistas del frontend")
public class BffAggregationController {

    private final BffAggregationService aggregationService;

    @GetMapping("/catalog-view")
    @Operation(
            summary = "Vista agregada de catálogo",
            description = "Retorna productos activos y categorías únicas ordenadas"
    )
    public Mono<ResponseEntity<CatalogViewResponse>> catalogView() {
        return aggregationService.getCatalogView().map(ResponseEntity::ok);
    }

    @GetMapping("/admin-dashboard")
    @Operation(
            summary = "Dashboard administrativo agregado",
            description = "Solo ADMIN: combina total de usuarios, total de productos y mensajes UNREAD",
            security = @SecurityRequirement(name = "bearerAuth")
    )
    public Mono<ResponseEntity<AdminDashboardResponse>> adminDashboard(
            @RequestHeader(value = HttpHeaders.AUTHORIZATION, required = false) String authorizationHeader
    ) {
        return aggregationService.getAdminDashboard(authorizationHeader).map(ResponseEntity::ok);
    }
}
