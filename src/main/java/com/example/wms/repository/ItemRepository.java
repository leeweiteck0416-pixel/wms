package com.example.wms.repository;

import com.example.wms.entity.Item;
import java.util.List;
import java.util.Optional;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ItemRepository extends JpaRepository<Item, Long> {

    Optional<Item> findByWarehouseAndSku(String warehouse, String sku);

    boolean existsByWarehouseAndSku(String warehouse, String sku);

    List<Item> findByWarehouse(String warehouse);

    List<Item> findByNameContainingIgnoreCase(String name);
}