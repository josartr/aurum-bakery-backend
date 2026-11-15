package com.tienda.bff.controller;

import com.tienda.bff.service.BffProxyService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@RestController
@RequiredArgsConstructor
@Hidden
public class BffProxyController {

    private final BffProxyService bffProxyService;

    @RequestMapping("/api/auth/**")
    public Mono<ResponseEntity<byte[]>> proxyAuth(ServerWebExchange exchange) {
        return bffProxyService.forwardToUserAuth(exchange);
    }

    @RequestMapping("/api/users/**")
    public Mono<ResponseEntity<byte[]>> proxyUsers(ServerWebExchange exchange) {
        return bffProxyService.forwardToUserAuth(exchange);
    }

    @RequestMapping("/api/products/**")
    public Mono<ResponseEntity<byte[]>> proxyProducts(ServerWebExchange exchange) {
        return bffProxyService.forwardToCatalog(exchange);
    }

    @RequestMapping("/api/contact/**")
    public Mono<ResponseEntity<byte[]>> proxyContact(ServerWebExchange exchange) {
        return bffProxyService.forwardToContact(exchange);
    }
}
