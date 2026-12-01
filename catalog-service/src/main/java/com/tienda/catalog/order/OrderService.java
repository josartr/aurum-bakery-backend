package com.tienda.catalog.order;

import com.tienda.catalog.entity.Product;
import com.tienda.catalog.entity.ProductSize;
import com.tienda.catalog.exception.BusinessException;
import com.tienda.catalog.exception.ResourceNotFoundException;
import com.tienda.catalog.order.OrderDtos.CheckoutItem;
import com.tienda.catalog.order.OrderDtos.CheckoutRequest;
import com.tienda.catalog.order.OrderDtos.CheckoutResponse;
import com.tienda.catalog.order.OrderDtos.OrderItemResponse;
import com.tienda.catalog.order.OrderDtos.OrderResponse;
import com.tienda.catalog.payment.TransbankClient;
import com.tienda.catalog.payment.TransbankDtos.CommitResponse;
import com.tienda.catalog.payment.TransbankDtos.CreateResponse;
import com.tienda.catalog.repository.ProductRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.security.access.AccessDeniedException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.OffsetDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * Lógica de negocio de pedidos y pagos.
 *
 * Reglas principales:
 * 1. El precio SIEMPRE sale de la base de datos (nunca del frontend).
 * 2. Se valida stock antes de cobrar, y se descuenta solo cuando Webpay aprueba.
 * 3. Despacho cuesta $4.500; retiro en tienda es gratis.
 * 4. Un cliente solo puede ver sus propios pedidos; ADMIN y SELLER ven todos.
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class OrderService {

    public static final BigDecimal DELIVERY_FEE = new BigDecimal("4500");
    private static final DateTimeFormatter BUY_ORDER_FORMAT = DateTimeFormatter.ofPattern("yyMMddHHmmss");

    private final OrderRepository orderRepository;
    private final ProductRepository productRepository;
    private final TransbankClient transbankClient;

    @Value("${transbank.return-url}")
    private String returnUrl;

    /**
     * Crea el pedido en estado PENDING_PAYMENT e inicia la transacción en Webpay.
     * Si Transbank falla, @Transactional hace rollback y el pedido no queda guardado.
     */
    @Transactional
    public CheckoutResponse checkout(String userEmail, CheckoutRequest request) {
        if (request.deliveryType() == DeliveryType.DESPACHO && !StringUtils.hasText(request.deliveryAddress())) {
            throw new BusinessException("La dirección es obligatoria para despacho", HttpStatus.BAD_REQUEST);
        }

        CustomerOrder order = CustomerOrder.builder()
                .buyOrder(generateBuyOrder())
                .userEmail(userEmail)
                .customerName(request.customerName().trim())
                .deliveryType(request.deliveryType())
                .deliveryAddress(request.deliveryType() == DeliveryType.DESPACHO
                        ? request.deliveryAddress().trim()
                        : null)
                .notes(request.notes())
                .status(OrderStatus.PENDING_PAYMENT)
                .build();

        // Acumula la cantidad pedida por producto, para validar stock aunque
        // el mismo producto venga en varias líneas (ej. 2 tamaños distintos).
        Map<Long, Integer> quantityByProduct = new HashMap<>();
        BigDecimal subtotal = BigDecimal.ZERO;

        for (CheckoutItem item : request.items()) {
            Product product = productRepository.findByIdAndActiveTrue(item.productId())
                    .orElseThrow(() -> new ResourceNotFoundException(
                            "Producto no disponible con id: " + item.productId()));

            int requested = quantityByProduct.merge(product.getId(), item.quantity(), Integer::sum);
            if (requested > product.getStock()) {
                throw new BusinessException(
                        "Stock insuficiente para " + product.getName() + " (disponible: " + product.getStock() + ")",
                        HttpStatus.CONFLICT);
            }

            ProductSize size = resolveSize(product, item.sizeLabel());
            BigDecimal unitPrice = size != null ? size.getPrice() : product.getPrice();
            BigDecimal lineTotal = unitPrice.multiply(BigDecimal.valueOf(item.quantity()));

            order.addItem(OrderItem.builder()
                    .productId(product.getId())
                    .productName(product.getName())
                    .sizeLabel(size != null ? size.getLabel() : null)
                    .optionLabel(item.option())
                    .unitPrice(unitPrice)
                    .quantity(item.quantity())
                    .lineTotal(lineTotal)
                    .build());

            subtotal = subtotal.add(lineTotal);
        }

        BigDecimal deliveryFee = request.deliveryType() == DeliveryType.DESPACHO ? DELIVERY_FEE : BigDecimal.ZERO;
        order.setSubtotal(subtotal);
        order.setDeliveryFee(deliveryFee);
        order.setTotal(subtotal.add(deliveryFee));

        CustomerOrder saved = orderRepository.save(order);

        CreateResponse transaction = transbankClient.create(
                saved.getBuyOrder(),
                "S-" + saved.getId(),
                saved.getTotal(),
                returnUrl
        );
        saved.setTbkToken(transaction.token());

        log.info("Pedido {} creado por {} por ${}", saved.getBuyOrder(), userEmail, saved.getTotal());
        return new CheckoutResponse(saved.getBuyOrder(), saved.getTotal(), transaction.token(), transaction.url());
    }

    /**
     * Se ejecuta cuando el usuario vuelve de Webpay con token_ws.
     * Es idempotente: si el usuario recarga la página, no se confirma dos veces.
     */
    @Transactional
    public OrderResponse confirmPayment(String token) {
        CustomerOrder order = orderRepository.findByTbkToken(token)
                .orElseThrow(() -> new ResourceNotFoundException("No existe un pedido para el token recibido"));

        if (order.getStatus() != OrderStatus.PENDING_PAYMENT) {
            return toResponse(order);
        }

        CommitResponse result = transbankClient.commit(token);
        order.setPaymentResponseCode(result.responseCode());

        boolean sameAmount = result.amount() != null && result.amount() == order.getTotal().longValue();
        if (result.isApproved() && sameAmount) {
            order.setStatus(OrderStatus.PAID);
            order.setPaidAt(OffsetDateTime.now());
            order.setAuthorizationCode(result.authorizationCode());
            if (result.cardDetail() != null) {
                order.setCardLastDigits(result.cardDetail().cardNumber());
            }
            discountStock(order);
        } else {
            order.setStatus(OrderStatus.REJECTED);
        }

        log.info("Pedido {} confirmado con estado {}", order.getBuyOrder(), order.getStatus());
        return toResponse(order);
    }

    /** El usuario anuló el pago en Webpay o se acabó el tiempo. */
    @Transactional
    public void cancelPayment(String buyOrder) {
        if (!StringUtils.hasText(buyOrder)) {
            return;
        }
        orderRepository.findByBuyOrder(buyOrder)
                .filter(order -> order.getStatus() == OrderStatus.PENDING_PAYMENT)
                .ifPresent(order -> order.setStatus(OrderStatus.CANCELLED));
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findByUser(String userEmail) {
        return orderRepository.findAllByUserEmailIgnoreCaseOrderByCreatedAtDesc(userEmail)
                .stream()
                .map(this::toResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public List<OrderResponse> findAll() {
        return orderRepository.findAllByOrderByCreatedAtDesc()
                .stream()
                .map(this::toResponse)
                .toList();
    }

    /** Un CLIENT solo puede ver su propio pedido; ADMIN y SELLER pueden ver cualquiera. */
    @Transactional(readOnly = true)
    public OrderResponse findByBuyOrder(String buyOrder, String requesterEmail, boolean canSeeAll) {
        CustomerOrder order = orderRepository.findByBuyOrder(buyOrder)
                .orElseThrow(() -> new ResourceNotFoundException("Pedido no encontrado: " + buyOrder));

        if (!canSeeAll && !order.getUserEmail().equalsIgnoreCase(requesterEmail)) {
            throw new AccessDeniedException("No puedes ver pedidos de otro usuario");
        }
        return toResponse(order);
    }

    // ----------------------------------------------------------------- helpers

    private ProductSize resolveSize(Product product, String sizeLabel) {
        List<ProductSize> sizes = product.getSizes();
        if (sizes == null || sizes.isEmpty()) {
            return null;
        }
        if (!StringUtils.hasText(sizeLabel)) {
            throw new BusinessException("Debes elegir un tamaño para " + product.getName(), HttpStatus.BAD_REQUEST);
        }
        return sizes.stream()
                .filter(size -> size.getLabel().equalsIgnoreCase(sizeLabel.trim()))
                .findFirst()
                .orElseThrow(() -> new BusinessException(
                        "Tamaño '" + sizeLabel + "' no válido para " + product.getName(), HttpStatus.BAD_REQUEST));
    }

    private void discountStock(CustomerOrder order) {
        for (OrderItem item : order.getItems()) {
            productRepository.findById(item.getProductId()).ifPresent(product ->
                    product.setStock(Math.max(0, product.getStock() - item.getQuantity())));
        }
    }

    /** Ej: AUR-251130221530123 (19 caracteres; Transbank permite hasta 26). */
    private String generateBuyOrder() {
        int random = ThreadLocalRandom.current().nextInt(100, 1000);
        return "AUR-" + OffsetDateTime.now().format(BUY_ORDER_FORMAT) + random;
    }

    private OrderResponse toResponse(CustomerOrder order) {
        List<OrderItemResponse> items = order.getItems().stream()
                .map(item -> new OrderItemResponse(
                        item.getProductId(),
                        item.getProductName(),
                        item.getSizeLabel(),
                        item.getOptionLabel(),
                        item.getUnitPrice(),
                        item.getQuantity(),
                        item.getLineTotal()))
                .toList();

        return new OrderResponse(
                order.getId(),
                order.getBuyOrder(),
                order.getUserEmail(),
                order.getCustomerName(),
                order.getDeliveryType(),
                order.getDeliveryAddress(),
                order.getNotes(),
                order.getSubtotal(),
                order.getDeliveryFee(),
                order.getTotal(),
                order.getStatus(),
                order.getAuthorizationCode(),
                order.getCardLastDigits(),
                order.getCreatedAt(),
                order.getPaidAt(),
                items
        );
    }
}
