package com.tienda.catalog.payment;

import com.tienda.catalog.payment.TransbankDtos.CommitResponse;
import com.tienda.catalog.payment.TransbankDtos.CreateRequest;
import com.tienda.catalog.payment.TransbankDtos.CreateResponse;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.stereotype.Component;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.RestClientException;

import java.math.BigDecimal;

/**
 * Cliente HTTP hacia la API REST de Transbank Webpay Plus.
 *
 * Igual que el frontend llama a nuestro backend con axios, aquí el backend
 * llama a Transbank con RestClient: es "otra API REST", autenticada con
 * los headers Tbk-Api-Key-Id (código de comercio) y Tbk-Api-Key-Secret.
 */
@Component
public class TransbankClient {

    private static final String TRANSACTIONS_PATH = "/rswebpaytransaction/api/webpay/v1.2/transactions";

    private final RestClient restClient;

    public TransbankClient(
            RestClient.Builder builder,
            @Value("${transbank.base-url}") String baseUrl,
            @Value("${transbank.commerce-code}") String commerceCode,
            @Value("${transbank.api-key}") String apiKey
    ) {
        this.restClient = builder
                .baseUrl(baseUrl)
                .defaultHeader("Tbk-Api-Key-Id", commerceCode)
                .defaultHeader("Tbk-Api-Key-Secret", apiKey)
                .defaultHeader(HttpHeaders.CONTENT_TYPE, MediaType.APPLICATION_JSON_VALUE)
                .build();
    }

    /**
     * Paso 1 del flujo: crea la transacción en Transbank.
     * Devuelve token + url; el navegador debe enviar ese token a esa url.
     */
    public CreateResponse create(String buyOrder, String sessionId, BigDecimal amount, String returnUrl) {
        try {
            // En CLP no hay decimales: Transbank espera un entero.
            CreateRequest body = new CreateRequest(buyOrder, sessionId, amount.longValueExact(), returnUrl);
            return restClient.post()
                    .uri(TRANSACTIONS_PATH)
                    .body(body)
                    .retrieve()
                    .body(CreateResponse.class);
        } catch (RestClientException | ArithmeticException ex) {
            throw new PaymentException("No fue posible iniciar el pago con Webpay", ex);
        }
    }

    /**
     * Paso 3 del flujo: confirma (commit) la transacción cuando el usuario vuelve de Webpay.
     * Sin este commit el pago NO queda realizado, aunque el usuario haya ingresado su tarjeta.
     */
    public CommitResponse commit(String token) {
        try {
            return restClient.put()
                    .uri(TRANSACTIONS_PATH + "/{token}", token)
                    .retrieve()
                    .body(CommitResponse.class);
        } catch (RestClientException ex) {
            throw new PaymentException("No fue posible confirmar el pago con Webpay", ex);
        }
    }
}
