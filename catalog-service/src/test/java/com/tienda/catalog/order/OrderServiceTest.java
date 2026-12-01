package com.tienda.catalog.order;

import com.tienda.catalog.entity.Product;
import com.tienda.catalog.entity.ProductSize;
import com.tienda.catalog.exception.BusinessException;
import com.tienda.catalog.order.OrderDtos.CheckoutItem;
import com.tienda.catalog.order.OrderDtos.CheckoutRequest;
import com.tienda.catalog.order.OrderDtos.CheckoutResponse;
import com.tienda.catalog.order.OrderDtos.OrderResponse;
import com.tienda.catalog.payment.TransbankClient;
import com.tienda.catalog.payment.TransbankDtos.CardDetail;
import com.tienda.catalog.payment.TransbankDtos.CommitResponse;
import com.tienda.catalog.payment.TransbankDtos.CreateResponse;
import com.tienda.catalog.repository.ProductRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;
import org.springframework.test.util.ReflectionTestUtils;

import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {

    private static final String RETURN_URL = "http://localhost:8080/api/v1/payments/webpay/return";

    @Mock
    private OrderRepository orderRepository;

    @Mock
    private ProductRepository productRepository;

    @Mock
    private TransbankClient transbankClient;

    @InjectMocks
    private OrderService orderService;

    private Product croissant;
    private Product torta;

    @BeforeEach
    void setUp() {
        ReflectionTestUtils.setField(orderService, "returnUrl", RETURN_URL);

        croissant = Product.builder()
                .id(1L).name("Croissant clásico").price(new BigDecimal("3900"))
                .stock(10).category("Bollería").active(true).build();

        torta = Product.builder()
                .id(2L).name("Torta Aurum").price(new BigDecimal("40990"))
                .stock(3).category("Tortas").active(true).build();
        torta.getSizes().add(ProductSize.builder().product(torta).label("10 porciones").price(new BigDecimal("40990")).build());
        torta.getSizes().add(ProductSize.builder().product(torta).label("15 porciones").price(new BigDecimal("52990")).build());
    }

    private CheckoutRequest request(DeliveryType type, String address, CheckoutItem... items) {
        return new CheckoutRequest(List.of(items), type, "Camila", address, null);
    }

    @Test
    void checkout_calculaTotalConPreciosDeLaBD_yTamanoElegido() {
        when(productRepository.findByIdAndActiveTrue(1L)).thenReturn(Optional.of(croissant));
        when(productRepository.findByIdAndActiveTrue(2L)).thenReturn(Optional.of(torta));
        when(orderRepository.save(any(CustomerOrder.class))).thenAnswer(inv -> {
            CustomerOrder o = inv.getArgument(0);
            o.setId(7L);
            return o;
        });
        when(transbankClient.create(anyString(), eq("S-7"), any(BigDecimal.class), eq(RETURN_URL)))
                .thenReturn(new CreateResponse("tok-123", "https://webpay3gint.transbank.cl/webpayserver/initTransaction"));

        CheckoutResponse response = orderService.checkout("camila@mail.cl", request(
                DeliveryType.DESPACHO, "Av. Siempre Viva 742",
                new CheckoutItem(1L, null, "Clásico", 2),          // 2 x 3.900  =  7.800
                new CheckoutItem(2L, "15 porciones", "Red velvet", 1) // 1 x 52.990 = 52.990
        ));

        // 7.800 + 52.990 + 4.500 de despacho
        assertThat(response.total()).isEqualByComparingTo("65290");
        assertThat(response.token()).isEqualTo("tok-123");
        assertThat(response.buyOrder()).startsWith("AUR-").hasSizeLessThanOrEqualTo(26);

        ArgumentCaptor<CustomerOrder> captor = ArgumentCaptor.forClass(CustomerOrder.class);
        verify(orderRepository).save(captor.capture());
        assertThat(captor.getValue().getStatus()).isEqualTo(OrderStatus.PENDING_PAYMENT);
        assertThat(captor.getValue().getUserEmail()).isEqualTo("camila@mail.cl");
    }

    @Test
    void checkout_sinStockSuficiente_lanza409_yNoLlamaATransbank() {
        when(productRepository.findByIdAndActiveTrue(2L)).thenReturn(Optional.of(torta));

        assertThatThrownBy(() -> orderService.checkout("a@a.cl", request(
                DeliveryType.RETIRO, null,
                new CheckoutItem(2L, "10 porciones", null, 2),
                new CheckoutItem(2L, "15 porciones", null, 2)   // 2 + 2 = 4 > stock 3
        ))).isInstanceOf(BusinessException.class).hasMessageContaining("Stock insuficiente");

        verify(transbankClient, never()).create(anyString(), anyString(), any(), anyString());
    }

    @Test
    void checkout_productoConTamanos_sinTamano_esRechazado() {
        when(productRepository.findByIdAndActiveTrue(2L)).thenReturn(Optional.of(torta));

        assertThatThrownBy(() -> orderService.checkout("a@a.cl", request(
                DeliveryType.RETIRO, null, new CheckoutItem(2L, null, null, 1))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("tamaño");
    }

    @Test
    void checkout_despachoSinDireccion_esRechazado() {
        assertThatThrownBy(() -> orderService.checkout("a@a.cl", request(
                DeliveryType.DESPACHO, " ", new CheckoutItem(1L, null, null, 1))))
                .isInstanceOf(BusinessException.class)
                .hasMessageContaining("dirección");
    }

    @Test
    void confirmPayment_aprobado_marcaPagadoYDescuentaStock() {
        CustomerOrder order = pendingOrder();
        when(orderRepository.findByTbkToken("tok")).thenReturn(Optional.of(order));
        when(transbankClient.commit("tok")).thenReturn(new CommitResponse(
                "TSY", 7800L, "AUTHORIZED", order.getBuyOrder(), "S-1",
                new CardDetail("6623"), "1213", "VD", 0, 0));
        when(productRepository.findById(1L)).thenReturn(Optional.of(croissant));

        OrderResponse result = orderService.confirmPayment("tok");

        assertThat(result.status()).isEqualTo(OrderStatus.PAID);
        assertThat(result.cardLastDigits()).isEqualTo("6623");
        assertThat(croissant.getStock()).isEqualTo(8);
    }

    @Test
    void confirmPayment_rechazado_noDescuentaStock() {
        CustomerOrder order = pendingOrder();
        when(orderRepository.findByTbkToken("tok")).thenReturn(Optional.of(order));
        when(transbankClient.commit("tok")).thenReturn(new CommitResponse(
                "TSY", 7800L, "FAILED", order.getBuyOrder(), "S-1", null, null, "VN", -1, 0));

        OrderResponse result = orderService.confirmPayment("tok");

        assertThat(result.status()).isEqualTo(OrderStatus.REJECTED);
        verify(productRepository, never()).findById(any());
    }

    @Test
    void confirmPayment_yaProcesado_noVuelveAHacerCommit() {
        CustomerOrder order = pendingOrder();
        order.setStatus(OrderStatus.PAID);
        when(orderRepository.findByTbkToken("tok")).thenReturn(Optional.of(order));

        orderService.confirmPayment("tok");

        verify(transbankClient, never()).commit(anyString());
    }

    private CustomerOrder pendingOrder() {
        CustomerOrder order = CustomerOrder.builder()
                .id(1L).buyOrder("AUR-1").userEmail("a@a.cl").customerName("A")
                .deliveryType(DeliveryType.RETIRO)
                .subtotal(new BigDecimal("7800")).deliveryFee(BigDecimal.ZERO).total(new BigDecimal("7800"))
                .status(OrderStatus.PENDING_PAYMENT).tbkToken("tok")
                .build();
        order.addItem(OrderItem.builder()
                .productId(1L).productName("Croissant clásico")
                .unitPrice(new BigDecimal("3900")).quantity(2).lineTotal(new BigDecimal("7800"))
                .build());
        return order;
    }
}
