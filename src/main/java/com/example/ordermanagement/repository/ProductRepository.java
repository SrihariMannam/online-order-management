package com.example.ordermanagement.repository;

import com.example.ordermanagement.entity.Product;
import jakarta.persistence.LockModeType;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Lock;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ProductRepository extends JpaRepository<Product, Long> {

    Optional<Product> findBySku(String sku);

    boolean existsBySku(String sku);

    boolean existsBySkuAndIdNot(String sku, Long id);

    @Lock(LockModeType.PESSIMISTIC_WRITE)
    @Query("select p from Product p where p.id = :id")
    Optional<Product> findByIdForUpdate(@Param("id") Long id);

    @Query("""
            select p from Product p
            where (:search is null or lower(p.name) like lower(concat('%', :search, '%'))
               or lower(p.sku) like lower(concat('%', :search, '%')))
              and (:active is null or p.active = :active)
            """)
    Page<Product> searchAndFilter(
            @Param("search") String search,
            @Param("active") Boolean active,
            Pageable pageable);
}
