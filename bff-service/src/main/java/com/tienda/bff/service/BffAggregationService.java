package com.tienda.bff.service;

import com.tienda.bff.dto.BffDtos.AdminDashboardResponse;
import com.tienda.bff.dto.BffDtos.CatalogViewResponse;
import com.tienda.bff.dto.BffDtos.ContactMessageItem;
import com.tienda.bff.dto.BffDtos.ProductItem;
import com.tienda.bff.dto.BffDtos.UserItem;
import com.tienda.bff.security.JwtTokenInspector;
import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.http.HttpHeaders;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.reactive.function.client.WebClient;
import reactor.core.publisher.Mono;

import java.util.List;

@Service
@RequiredArgsConstructor
public class BffAggregationService {

    @Qualifier("userAuthWebClient")
    private final WebClient userAuthWebClient;

    @Qualifier("catalogWebClient")
    private final WebClient catalogWebClient;

    @Qualifier("contactWebClient")
    private final WebClient contactWebClient;

    private final JwtTokenInspector jwtTokenInspector;

    public Mono<CatalogViewResponse> getCatalogView() {
        return catalogWebClient.get()
                .uri("/api/v1/products")
                .retrieve()
                .bodyToFlux(ProductItem.class)
                .collectList()
                .map(products -> {
                    List<String> categories = products.stream()
                            .map(ProductItem::category)
                            .filter(StringUtils::hasText)
                            .distinct()
                            .sorted(String.CASE_INSENSITIVE_ORDER)
                            .toList();
                    return new CatalogViewResponse(products, categories, products.size());
                });
    }

    public Mono<AdminDashboardResponse> getAdminDashboard(String authorizationHeader) {
        jwtTokenInspector.requireAdmin(authorizationHeader);

        Mono<List<UserItem>> usersMono = userAuthWebClient.get()
                .uri("/api/v1/users")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .bodyToFlux(UserItem.class)
                .collectList();

        Mono<List<ProductItem>> productsMono = catalogWebClient.get()
                .uri("/api/v1/products")
                .retrieve()
                .bodyToFlux(ProductItem.class)
                .collectList();

        Mono<List<ContactMessageItem>> unreadMessagesMono = contactWebClient.get()
                .uri("/api/v1/contact?status=UNREAD")
                .header(HttpHeaders.AUTHORIZATION, authorizationHeader)
                .retrieve()
                .bodyToFlux(ContactMessageItem.class)
                .collectList();

        return Mono.zip(usersMono, productsMono, unreadMessagesMono)
                .map(tuple -> {
                    List<UserItem> users = tuple.getT1();
                    List<ProductItem> products = tuple.getT2();
                    List<ContactMessageItem> unreadMessages = tuple.getT3();
                    return new AdminDashboardResponse(
                            users.size(),
                            products.size(),
                            unreadMessages.size(),
                            unreadMessages
                    );
                });
    }
}
