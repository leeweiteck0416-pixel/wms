package com.example.wms.service;

import com.example.wms.entity.Item;
import com.example.wms.repository.ItemRepository;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService {

    private static final int MAX_RETRIES = 3;

    private final ItemRepository itemRepository;
    private final ItemStockTxService itemStockTxService;

    public ItemService(ItemRepository itemRepository, ItemStockTxService itemStockTxService) {
        this.itemRepository = itemRepository;
        this.itemStockTxService = itemStockTxService;
    }

    public List<Item> findAll(String warehouse) {
        if (warehouse != null && !warehouse.isBlank()) {
            return itemRepository.findByWarehouse(warehouse.trim());
        }
        return itemRepository.findAll();
    }

    @Transactional
    public Item create(String sku, String name, BigDecimal qty, String warehouse) {
        if (qty == null || qty.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("qty must be >= 0");
        }
        String normalizedSku = sku == null ? "" : sku.trim();
        String normalizedWarehouse = (warehouse == null || warehouse.isBlank())
                ? "MAIN"
                : warehouse.trim();

        if (itemRepository.existsByWarehouseAndSku(normalizedWarehouse, normalizedSku)) {
            throw new IllegalArgumentException(
                    "sku already exists in warehouse " + normalizedWarehouse + ": " + normalizedSku);
        }
        return itemRepository.save(new Item(normalizedSku, name, qty, normalizedWarehouse));
    }

    public Item adjustQty(Long id, BigDecimal delta) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("delta must not be zero");
        }

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                return itemStockTxService.adjustQtyOnce(id, delta);
            } catch (ObjectOptimisticLockingFailureException ex) {
                if (attempt == MAX_RETRIES) {
                    throw ex;
                }
                sleepQuietly(15L * attempt);
            }
        }
        throw new IllegalStateException("unreachable");
    }

    @Transactional
    public void delete(Long id) {
        if (!itemRepository.existsById(id)) {
            throw new IllegalArgumentException("item not found: " + id);
        }
        itemRepository.deleteById(id);
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}