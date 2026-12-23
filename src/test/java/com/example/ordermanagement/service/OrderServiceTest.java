package com.example.ordermanagement.service;

import static org.junit.jupiter.api.Assertions.*;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.*;

import com.example.ordermanagement.config.DiscountProperties;
import com.example.ordermanagement.dto.OrderItemRequest;
import com.example.ordermanagement.dto.OrderRequest;
import com.example.ordermanagement.entity.Customer;
import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.entity.OrderStatus;
import com.example.ordermanagement.entity.Product;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.CustomerRepository;
import com.example.ordermanagement.repository.OrderRepository;
import com.example.ordermanagement.repository.ProductRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderServiceTest {
    @Mock CustomerRepository customers;
    @Mock ProductRepository products;
    @Mock OrderRepository orders;
    OrderService service;
    Customer customer;

    @BeforeEach void setup() {
        DiscountProperties properties = new DiscountProperties();
        service = new OrderService(customers, products, orders, new DiscountService(properties));
        customer = mock(Customer.class);
        when(customer.getId()).thenReturn(1L);
        when(customers.findById(1L)).thenReturn(Optional.of(customer));
    }

    private Product product(long id, String price, int stock, boolean active) {
        Product product = mock(Product.class);
        when(product.getId()).thenReturn(id); when(product.getName()).thenReturn("Item " + id);
        when(product.getPrice()).thenReturn(new BigDecimal(price)); when(product.getStockQuantity()).thenReturn(stock);
        when(product.getActive()).thenReturn(active);
        return product;
    }
    private OrderRequest request(OrderItemRequest... items) { return new OrderRequest(1L, List.of(items)); }
    private Order saved(Order order) { return order; }

    @Test void placesOrderMergesDuplicatesAndCapturesPrice() {
        Product p = product(4, "3000.00", 10, true);
        when(products.findByIdForUpdate(4L)).thenReturn(Optional.of(p));
        when(orders.save(any(Order.class))).thenAnswer(i -> saved(i.getArgument(0)));
        var response = service.placeOrder(request(new OrderItemRequest(4L, 1), new OrderItemRequest(4L, 1)));
        assertEquals(2, response.items().getFirst().quantity());
        assertEquals(new BigDecimal("6000.00"), response.subtotal());
        assertEquals(new BigDecimal("300.00"), response.discount());
        assertEquals(new BigDecimal("5700.00"), response.totalAmount());
        assertEquals(8, p.getStockQuantity());
        assertEquals(new BigDecimal("3000.00"), response.items().getFirst().unitPrice());
        assertEquals(OrderStatus.PLACED, response.status());
    }

    @Test void rejectsInsufficientStockAndDoesNotPersist() {
        Product p = product(2, "20.00", 1, true);
        when(products.findByIdForUpdate(2L)).thenReturn(Optional.of(p));
        assertThrows(ConflictException.class, () -> service.placeOrder(request(new OrderItemRequest(2L, 2))));
        verify(orders, never()).save(any());
    }

    @Test void rejectsInactiveAndMissingProducts() {
        when(products.findByIdForUpdate(2L)).thenReturn(Optional.of(product(2, "10.00", 5, false)));
        assertThrows(ConflictException.class, () -> service.placeOrder(request(new OrderItemRequest(2L, 1))));
        when(products.findByIdForUpdate(3L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.placeOrder(request(new OrderItemRequest(3L, 1))));
        verify(orders, never()).save(any());
    }

    @Test void rejectsMissingCustomer() {
        when(customers.findById(1L)).thenReturn(Optional.empty());
        assertThrows(ResourceNotFoundException.class, () -> service.placeOrder(request(new OrderItemRequest(2L, 1))));
        verifyNoInteractions(products);
    }
}
