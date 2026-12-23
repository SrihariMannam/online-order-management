package com.example.ordermanagement.service;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.entity.OrderItem;
import com.example.ordermanagement.entity.OrderStatus;
import com.example.ordermanagement.entity.Product;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.OrderRepository;
import com.example.ordermanagement.repository.ProductRepository;
import java.util.List;
import java.util.Optional;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InOrder;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

@ExtendWith(MockitoExtension.class)
class OrderLifecycleServiceTest {

	@Mock
	private OrderRepository orderRepository;

	@Mock
	private ProductRepository productRepository;

	@InjectMocks
	private OrderLifecycleService orderLifecycleService;

	private Order order;

	@BeforeEach
	void setUp() {
		order = org.mockito.Mockito.mock(Order.class);
		when(orderRepository.findByIdForUpdate(1L)).thenReturn(Optional.of(order));
		when(orderRepository.save(order)).thenReturn(order);
	}

	@Test
	void transitionsPlacedOrderToPaid() {
		when(order.getStatus()).thenReturn(OrderStatus.PLACED);

		orderLifecycleService.updateStatus(1L, OrderStatus.PAID);

		verify(order).setStatus(OrderStatus.PAID);
		verify(orderRepository).save(order);
	}

	@Test
	void transitionsPaidOrderToShipped() {
		when(order.getStatus()).thenReturn(OrderStatus.PAID);

		orderLifecycleService.updateStatus(1L, OrderStatus.SHIPPED);

		verify(order).setStatus(OrderStatus.SHIPPED);
	}

	@Test
	void rejectsEveryUnsupportedTransition() {
		when(order.getStatus()).thenReturn(OrderStatus.SHIPPED);

		assertThrows(ConflictException.class,
				() -> orderLifecycleService.updateStatus(1L, OrderStatus.PAID));

		verify(order, never()).setStatus(OrderStatus.PAID);
		verify(orderRepository, never()).save(order);
	}

	@Test
	void cancelsPlacedOrderAndRestoresStock() {
		Product product = product(10L, 7);
		OrderItem item = item(product, 3);
		when(order.getStatus()).thenReturn(OrderStatus.PLACED);
		when(order.getItems()).thenReturn(List.of(item));
		when(productRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(product));
		when(productRepository.save(product)).thenReturn(product);

		orderLifecycleService.cancelOrder(1L);

		assertEquals(10, product.getStockQuantity());
		verify(order).setStatus(OrderStatus.CANCELLED);
		verify(productRepository).findByIdForUpdate(10L);
	}

	@Test
	void cancelsPaidOrderAndRestoresStock() {
		Product product = product(10L, 4);
		when(order.getStatus()).thenReturn(OrderStatus.PAID);
		when(order.getItems()).thenReturn(List.of(item(product, 2)));
		when(productRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(product));
		when(productRepository.save(product)).thenReturn(product);

		orderLifecycleService.cancelOrder(1L);

		assertEquals(6, product.getStockQuantity());
		verify(order).setStatus(OrderStatus.CANCELLED);
	}

	@Test
	void rejectsShippedOrderCancellationWithoutRestoringStock() {
		when(order.getStatus()).thenReturn(OrderStatus.SHIPPED);

		assertThrows(ConflictException.class, () -> orderLifecycleService.cancelOrder(1L));

		verify(productRepository, never()).findByIdForUpdate(org.mockito.ArgumentMatchers.anyLong());
	}

	@Test
	void repeatedCancellationDoesNotRestoreStockAgain() {
		Product product = product(10L, 5);
		when(order.getStatus()).thenReturn(OrderStatus.PLACED, OrderStatus.CANCELLED);
		when(order.getItems()).thenReturn(List.of(item(product, 2)));
		when(productRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(product));
		when(productRepository.save(product)).thenReturn(product);

		orderLifecycleService.cancelOrder(1L);
		assertThrows(ConflictException.class, () -> orderLifecycleService.cancelOrder(1L));

		assertEquals(7, product.getStockQuantity());
		verify(productRepository).findByIdForUpdate(10L);
	}

	@Test
	void locksProductsInAscendingIdOrder() {
		Product first = product(2L, 0);
		Product second = product(9L, 0);
		when(order.getStatus()).thenReturn(OrderStatus.PLACED);
		when(order.getItems()).thenReturn(List.of(item(second, 1), item(first, 1)));
		when(productRepository.findByIdForUpdate(2L)).thenReturn(Optional.of(first));
		when(productRepository.findByIdForUpdate(9L)).thenReturn(Optional.of(second));
		when(productRepository.save(first)).thenReturn(first);
		when(productRepository.save(second)).thenReturn(second);

		orderLifecycleService.cancelOrder(1L);

		InOrder locks = inOrder(productRepository);
		locks.verify(productRepository).findByIdForUpdate(2L);
		locks.verify(productRepository).findByIdForUpdate(9L);
	}

	@Test
	void statusUpdateToCancelledUsesCancellationStockRestoration() {
		Product product = product(10L, 3);
		when(order.getStatus()).thenReturn(OrderStatus.PAID);
		when(order.getItems()).thenReturn(List.of(item(product, 4)));
		when(productRepository.findByIdForUpdate(10L)).thenReturn(Optional.of(product));
		when(productRepository.save(product)).thenReturn(product);

		orderLifecycleService.updateStatus(1L, OrderStatus.CANCELLED);

		assertEquals(7, product.getStockQuantity());
		verify(order).setStatus(OrderStatus.CANCELLED);
	}

	@Test
	void throwsNotFoundWhenOrderDoesNotExist() {
		when(orderRepository.findByIdForUpdate(99L)).thenReturn(Optional.empty());

		assertThrows(ResourceNotFoundException.class,
				() -> orderLifecycleService.cancelOrder(99L));
	}

	private Product product(Long id, int stock) {
		Product product = new Product();
		product.setId(id);
		product.setStockQuantity(stock);
		return product;
	}

	private OrderItem item(Product product, int quantity) {
		OrderItem item = org.mockito.Mockito.mock(OrderItem.class);
		when(item.getProduct()).thenReturn(product);
		when(item.getQuantity()).thenReturn(quantity);
		return item;
	}
}
