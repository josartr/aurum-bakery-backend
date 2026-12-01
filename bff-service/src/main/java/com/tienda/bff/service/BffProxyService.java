package com.tienda.bff.service;

import lombok.RequiredArgsConstructor;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.core.io.buffer.DataBufferUtils;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpMethod;
import org.springframework.http.ResponseEntity;
import org.springframework.http.server.reactive.ServerHttpRequest;
import org.springframework.stereotype.Service;
import org.springframework.web.reactive.function.client.WebClient;
import org.springframework.web.server.ServerWebExchange;
import reactor.core.publisher.Mono;

@Service
@RequiredArgsConstructor
public class BffProxyService {

    @Qualifier("userAuthWebClient")
    private final WebClient userAuthWebClient;

    @Qualifier("catalogWebClient")
    private final WebClient catalogWebClient;

    @Qualifier("contactWebClient")
    private final WebClient contactWebClient;

    public Mono<ResponseEntity<byte[]>> forwardToUserAuth(ServerWebExchange exchange) {
        return forward(userAuthWebClient, exchange);
    }

    public Mono<ResponseEntity<byte[]>> forwardToCatalog(ServerWebExchange exchange) {
        return forward(catalogWebClient, exchange);
    }

    public Mono<ResponseEntity<byte[]>> forwardToContact(ServerWebExchange exchange) {
        return forward(contactWebClient, exchange);
    }

    private Mono<ResponseEntity<byte[]>> forward(WebClient client, ServerWebExchange exchange) {
        ServerHttpRequest request = exchange.getRequest();
        HttpMethod method = request.getMethod();
        String path = request.getURI().getRawPath();
        String query = request.getURI().getRawQuery();
        String targetUri = (query != null && !query.isBlank()) ? path + "?" + query : path;

        return DataBufferUtils.join(request.getBody())
                .map(dataBuffer -> {
                    byte[] bytes = new byte[dataBuffer.readableByteCount()];
                    dataBuffer.read(bytes);
                    DataBufferUtils.release(dataBuffer);
                    return bytes;
                })
                .defaultIfEmpty(new byte[0])
                .flatMap(bodyBytes -> {
                    WebClient.RequestBodySpec spec = client
                            .method(method)
                            .uri(targetUri)
                            .headers(headers -> copyRequestHeaders(request.getHeaders(), headers));

                    WebClient.RequestHeadersSpec<?> readySpec = bodyBytes.length > 0
                            ? spec.bodyValue(bodyBytes)
                            : spec;

                    return readySpec.exchangeToMono(response ->
                            response.bodyToMono(byte[].class)
                                    .defaultIfEmpty(new byte[0])
                                    .map(respBytes -> {
                                        HttpHeaders respHeaders = new HttpHeaders();
                                        if (response.headers().contentType().isPresent()) {
                                            respHeaders.setContentType(response.headers().contentType().get());
                                        }
                                        // Se copia Location para que funcionen las redirecciones 302
                                        // (ej. el retorno de Webpay hacia la página de resultado del front).
                                        String location = response.headers().asHttpHeaders().getFirst(HttpHeaders.LOCATION);
                                        if (location != null) {
                                            respHeaders.set(HttpHeaders.LOCATION, location);
                                        }
                                        return ResponseEntity
                                                .status(response.statusCode())
                                                .headers(respHeaders)
                                                .body(respBytes);
                                    })
                    );
                });
    }

    private void copyRequestHeaders(HttpHeaders source, HttpHeaders target) {
        source.forEach((key, values) -> {
            if (!HttpHeaders.HOST.equalsIgnoreCase(key)
                    && !HttpHeaders.CONTENT_LENGTH.equalsIgnoreCase(key)) {
                target.addAll(key, values);
            }
        });
    }
}
