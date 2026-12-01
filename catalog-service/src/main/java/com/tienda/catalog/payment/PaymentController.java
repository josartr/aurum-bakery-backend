package com.tienda.catalog.payment;

import com.tienda.catalog.order.OrderDtos.OrderResponse;
import com.tienda.catalog.order.OrderService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestMethod;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.net.URI;
import java.net.URLEncoder;
import java.nio.charset.StandardCharsets;

/**
 * return_url de Webpay. El NAVEGADOR del cliente llega aquí (no un fetch),
 * por eso este endpoint es público y responde con una redirección 302 hacia React.
 *
 * Casos que define Transbank:
 * - Pago terminado (aprobado o rechazado): llega token_ws          → hay que hacer commit.
 * - Usuario anuló el pago:               llega TBK_TOKEN          → pedido CANCELLED.
 * - Timeout en el formulario:            solo TBK_ORDEN_COMPRA    → pedido CANCELLED.
 */
@Slf4j
@RestController
@RequiredArgsConstructor
@Tag(name = "Pagos Webpay", description = "Retorno desde Transbank (uso del navegador, no del frontend)")
public class PaymentController {

    private final OrderService orderService;

    @Value("${app.frontend-url}")
    private String frontendUrl;

    @RequestMapping(value = "/api/v1/payments/webpay/return", method = {RequestMethod.GET, RequestMethod.POST})
    @Operation(summary = "Retorno de Webpay", description = "Confirma la transacción y redirige al frontend")
    public ResponseEntity<Void> webpayReturn(
            @RequestParam(name = "token_ws", required = false) String tokenWs,
            @RequestParam(name = "TBK_TOKEN", required = false) String tbkToken,
            @RequestParam(name = "TBK_ORDEN_COMPRA", required = false) String tbkBuyOrder
    ) {
        String status;
        String buyOrder = tbkBuyOrder;

        if (tokenWs != null && tbkToken == null) {
            try {
                OrderResponse order = orderService.confirmPayment(tokenWs);
                status = order.status().name();
                buyOrder = order.buyOrder();
            } catch (RuntimeException ex) {
                log.error("Error confirmando pago Webpay", ex);
                status = "ERROR";
            }
        } else {
            orderService.cancelPayment(tbkBuyOrder);
            status = "CANCELLED";
        }

        String target = frontendUrl + "/#/pago/resultado?status=" + encode(status)
                + "&buyOrder=" + encode(buyOrder == null ? "" : buyOrder);
        return ResponseEntity.status(HttpStatus.FOUND).location(URI.create(target)).build();
    }

    private static String encode(String value) {
        return URLEncoder.encode(value, StandardCharsets.UTF_8);
    }
}
