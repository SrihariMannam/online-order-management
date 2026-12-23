package com.example.ordermanagement.service;

import com.example.ordermanagement.dto.OrderItemRequest;
import com.example.ordermanagement.dto.OrderRequest;
import com.example.ordermanagement.dto.OrderResponse;
import com.example.ordermanagement.entity.Customer;
import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.entity.OrderItem;
import com.example.ordermanagement.entity.OrderStatus;
import com.example.ordermanagement.entity.Product;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.CustomerRepository;
import com.example.ordermanagement.repository.OrderRepository;
import com.example.ordermanagement.repository.ProductRepository;
import java.math.BigDecimal;
import java.math.RoundingMode;
import java.time.LocalDateTime;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderService {
    private final CustomerRepository customerRepository;
    private final ProductRepository productRepository;
    private final OrderRepository orderRepository;
    private final DiscountService discountService;
    public OrderService(CustomerRepository customerRepository, ProductRepository productRepository,
                        OrderRepository orderRepository, DiscountService discountService) {
        this.customerRepository = customerRepository; this.productRepository = productRepository;
        this.orderRepository = orderRepository; this.discountService = discountService;
    }

    @Transactional
    public OrderResponse placeOrder(OrderRequest request) {
        Customer customer = customerRepository.findById(request.customerId())
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found: " + request.customerId()));
        Map<Long, Integer> quantities = new TreeMap<>();
        for (OrderItemRequest item : request.items()) quantities.merge(item.productId(), item.quantity(), Math::addExact);
        Map<Long, Product> products = new TreeMap<>();
        for (Long productId : quantities.keySet()) {
            Product product = productRepository.findByIdForUpdate(productId)
                    .orElseThrow(() -> new ResourceNotFoundException("Product not found: " + productId));
            if (!Boolean.TRUE.equals(product.getActive())) throw new ConflictException("Product is inactive: " + productId);
            if (product.getStockQuantity() < quantities.get(productId))
                throw new ConflictException("Insufficient stock for product: " + productId);
            products.put(productId, product);
        }
        BigDecimal subtotal = new BigDecimal("0.00");
        Map<Long, BigDecimal> lineTotals = new TreeMap<>();
        for (var entry : quantities.entrySet()) {
            BigDecimal lineTotal = products.get(entry.getKey()).getPrice().multiply(BigDecimal.valueOf(entry.getValue()))
                    .setScale(2, RoundingMode.HALF_UP);
            lineTotals.put(entry.getKey(), lineTotal); subtotal = subtotal.add(lineTotal);
        }
        subtotal = subtotal.setScale(2, RoundingMode.HALF_UP);
        BigDecimal discount = discountService.calculateDiscount(subtotal);
        Order order = new Order(customer, OrderStatus.PLACED, LocalDateTime.now(), subtotal, discount,
                subtotal.subtract(discount).setScale(2, RoundingMode.HALF_UP));
        for (var entry : quantities.entrySet()) {
            Product product = products.get(entry.getKey());
            product.setStockQuantity(product.getStockQuantity() - entry.getValue());
            order.addItem(new OrderItem(product, entry.getValue(), product.getPrice().setScale(2, RoundingMode.HALF_UP),
                    lineTotals.get(entry.getKey())));
        }
        return OrderQueryService.toResponse(orderRepository.save(order));
    }
}
