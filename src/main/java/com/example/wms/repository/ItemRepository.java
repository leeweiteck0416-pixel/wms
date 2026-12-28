package com.example.wms.repository;

import com.example.wms.entity.Item;
import java.util.List;
import java.util.Optional;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface ItemRepository extends JpaRepository<Item, Long> {

    Optional<Item> findByWarehouseAndSku(String warehouse, String sku);

    boolean existsByWarehouseAndSku(String warehouse, String sku);

    List<Item> findByWarehouse(String warehouse);

    List<Item> findByNameContainingIgnoreCase(String name);

    Page<Item> findByWarehouse(String warehouse, Pageable pageable);

    @Query("""
            SELECT i FROM Item i
            WHERE LOWER(i.sku) LIKE LOWER(CONCAT('%', :q, '%'))
               OR LOWER(i.name) LIKE LOWER(CONCAT('%', :q, '%'))
            """)
    Page<Item> findByKeyword(@Param("q") String q, Pageable pageable);

    @Query("""
            SELECT i FROM Item i
            WHERE i.warehouse = :warehouse
              AND (
                   LOWER(i.sku) LIKE LOWER(CONCAT('%', :q, '%'))
                OR LOWER(i.name) LIKE LOWER(CONCAT('%', :q, '%'))
              )
            """)
    Page<Item> findByWarehouseAndKeyword(
            @Param("warehouse") String warehouse,
            @Param("q") String q,
            Pageable pageable);
}