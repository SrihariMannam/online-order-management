package com.example.ordermanagement.service;

import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.entity.OrderItem;
import com.example.ordermanagement.entity.OrderStatus;
import com.example.ordermanagement.entity.Product;
import com.example.ordermanagement.exception.ConflictException;
import com.example.ordermanagement.exception.ResourceNotFoundException;
import com.example.ordermanagement.repository.OrderRepository;
import com.example.ordermanagement.repository.ProductRepository;
import java.util.Map;
import java.util.TreeMap;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class OrderLifecycleService {

	private final OrderRepository orderRepository;
	private final ProductRepository productRepository;

	public OrderLifecycleService(OrderRepository orderRepository, ProductRepository productRepository) {
		this.orderRepository = orderRepository;
		this.productRepository = productRepository;
	}

	@Transactional
	public Order updateStatus(Long orderId, OrderStatus targetStatus) {
		Order order = findOrderForUpdate(orderId);
		if (targetStatus == OrderStatus.CANCELLED) {
			return cancelLockedOrder(order);
		}

		OrderStatus currentStatus = order.getStatus();
		boolean validTransition = (currentStatus == OrderStatus.PLACED && targetStatus == OrderStatus.PAID)
				|| (currentStatus == OrderStatus.PAID && targetStatus == OrderStatus.SHIPPED);
		if (!validTransition) {
			throw new ConflictException("Cannot change order status from " + currentStatus + " to " + targetStatus);
		}

		order.setStatus(targetStatus);
		return orderRepository.save(order);
	}

	@Transactional
	public Order cancelOrder(Long orderId) {
		return cancelLockedOrder(findOrderForUpdate(orderId));
	}

	private Order findOrderForUpdate(Long orderId) {
		return orderRepository.findByIdForUpdate(orderId)
				.orElseThrow(() -> new ResourceNotFoundException("Order not found with id: " + orderId));
	}

	private Order cancelLockedOrder(Order order) {
		OrderStatus currentStatus = order.getStatus();
		if (currentStatus != OrderStatus.PLACED && currentStatus != OrderStatus.PAID) {
			throw new ConflictException("Cannot cancel an order with status " + currentStatus);
		}

		restoreStock(order);
		order.setStatus(OrderStatus.CANCELLED);
		return orderRepository.save(order);
	}

	private void restoreStock(Order order) {
		Map<Long, Integer> quantitiesByProductId = new TreeMap<>();
		for (OrderItem item : order.getItems()) {
			if (item.getProduct() == null || item.getProduct().getId() == null
					|| item.getQuantity() == null || item.getQuantity() <= 0) {
				throw new ConflictException("Order contains an invalid item and its stock cannot be restored");
			}
			try {
				quantitiesByProductId.merge(item.getProduct().getId(), item.getQuantity(), Math::addExact);
			} catch (ArithmeticException exception) {
				throw new ConflictException("Order item quantity is too large to restore safely");
			}
		}

		for (Map.Entry<Long, Integer> entry : quantitiesByProductId.entrySet()) {
			Long productId = entry.getKey();
			Product product = productRepository.findByIdForUpdate(productId)
					.orElseThrow(() -> new ResourceNotFoundException(
							"Product not found while restoring order stock: " + productId));
			if (product.getStockQuantity() == null) {
				throw new ConflictException("Product stock is missing for product id: " + productId);
			}
			try {
				product.setStockQuantity(Math.addExact(product.getStockQuantity(), entry.getValue()));
			} catch (ArithmeticException exception) {
				throw new ConflictException("Restored stock exceeds the supported quantity for product id: " + productId);
			}
			productRepository.save(product);
		}
	}
}
