package com.tienda.catalog.payment;

import com.fasterxml.jackson.annotation.JsonIgnoreProperties;
import com.fasterxml.jackson.annotation.JsonProperty;

/**
 * Formato JSON de la API REST de Webpay Plus v1.2.
 * Transbank usa snake_case (buy_order), Java usa camelCase (buyOrder):
 * {@code @JsonProperty} traduce entre ambos.
 */
public final class TransbankDtos {

    private TransbankDtos() {
    }

    /** Body de POST /transactions (crear transacción). */
    public record CreateRequest(
            @JsonProperty("buy_order") String buyOrder,
            @JsonProperty("session_id") String sessionId,
            @JsonProperty("amount") Long amount,
            @JsonProperty("return_url") String returnUrl
    ) {
    }

    /** Respuesta: token de la transacción + URL del formulario de pago de Webpay. */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CreateResponse(
            @JsonProperty("token") String token,
            @JsonProperty("url") String url
    ) {
    }

    /** Respuesta de PUT /transactions/{token} (confirmar transacción). */
    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CommitResponse(
            @JsonProperty("vci") String vci,
            @JsonProperty("amount") Long amount,
            @JsonProperty("status") String status,
            @JsonProperty("buy_order") String buyOrder,
            @JsonProperty("session_id") String sessionId,
            @JsonProperty("card_detail") CardDetail cardDetail,
            @JsonProperty("authorization_code") String authorizationCode,
            @JsonProperty("payment_type_code") String paymentTypeCode,
            @JsonProperty("response_code") Integer responseCode,
            @JsonProperty("installments_number") Integer installmentsNumber
    ) {
        /** Webpay aprueba solo si status = AUTHORIZED y response_code = 0. */
        public boolean isApproved() {
            return "AUTHORIZED".equals(status) && responseCode != null && responseCode == 0;
        }
    }

    @JsonIgnoreProperties(ignoreUnknown = true)
    public record CardDetail(
            @JsonProperty("card_number") String cardNumber
    ) {
    }
}
