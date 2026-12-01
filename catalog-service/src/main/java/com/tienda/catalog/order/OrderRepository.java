package com.tienda.catalog.order;

import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface OrderRepository extends JpaRepository<CustomerOrder, Long> {

    Optional<CustomerOrder> findByBuyOrder(String buyOrder);

    Optional<CustomerOrder> findByTbkToken(String tbkToken);

    List<CustomerOrder> findAllByUserEmailIgnoreCaseOrderByCreatedAtDesc(String userEmail);

    List<CustomerOrder> findAllByOrderByCreatedAtDesc();
}
