package com.example.ordermanagement.repository;

import com.example.ordermanagement.entity.Order;
import com.example.ordermanagement.entity.OrderStatus;
import jakarta.persistence.LockModeType;
import java.time.LocalDateTime;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface OrderRepository extends JpaRepository<Order, Long> {
    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findByIdForUpdate(@Param("id") Long id);

    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    @Query(value = "select o from Order o", countQuery = "select count(o) from Order o")
    Page<Order> findAllWithDetails(Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    @Query(value = "select o from Order o where o.customer.id = :customerId",
           countQuery = "select count(o) from Order o where o.customer.id = :customerId")
    Page<Order> findByCustomerIdWithDetails(@Param("customerId") Long customerId, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    @Query(value = "select o from Order o where (:status is null or o.status = :status) and "
            + "(:fromDate is null or o.orderDate >= :fromDate) and (:toDate is null or o.orderDate <= :toDate)",
           countQuery = "select count(o) from Order o where (:status is null or o.status = :status) and "
            + "(:fromDate is null or o.orderDate >= :fromDate) and (:toDate is null or o.orderDate <= :toDate)")
    Page<Order> search(@Param("status") OrderStatus status, @Param("fromDate") LocalDateTime fromDate,
                       @Param("toDate") LocalDateTime toDate, Pageable pageable);

    @EntityGraph(attributePaths = {"customer", "items", "items.product"})
    @Query("select o from Order o where o.id = :id")
    Optional<Order> findDetailedById(@Param("id") Long id);
}
