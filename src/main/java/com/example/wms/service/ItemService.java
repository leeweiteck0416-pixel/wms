package com.example.wms.service;

import com.example.wms.entity.Item;
import com.example.wms.repository.ItemRepository;
import java.math.BigDecimal;
import java.util.List;
import java.util.Map;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.orm.ObjectOptimisticLockingFailureException;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemService {

    private static final int MAX_RETRIES = 3;

    private static final Map<String, String> SORT_FIELDS = Map.of(
            "id", "id",
            "sku", "sku",
            "name", "name",
            "warehouse", "warehouse",
            "qty", "qty",
            "updatedAt", "updatedAt",
            "version", "version"
    );

    private final ItemRepository itemRepository;
    private final ItemStockTxService itemStockTxService;

    public ItemService(ItemRepository itemRepository, ItemStockTxService itemStockTxService) {
        this.itemRepository = itemRepository;
        this.itemStockTxService = itemStockTxService;
    }

    @Deprecated
    public List<Item> findAll(String warehouse) {
        if (warehouse != null && !warehouse.isBlank()) {
            return itemRepository.findByWarehouse(warehouse.trim());
        }
        return itemRepository.findAll();
    }

    @Transactional(readOnly = true)
    public Page<Item> findPage(String warehouse, String q, int page, int size, String sort) {
        Pageable pageable = PageRequest.of(page, size, parseSort(sort));
        String wh = (warehouse == null || warehouse.isBlank()) ? null : warehouse.trim();
        String keyword = (q == null || q.isBlank()) ? null : q.trim();

        if (wh != null && keyword != null) {
            return itemRepository.findByWarehouseAndKeyword(wh, keyword, pageable);
        }
        if (wh != null) {
            return itemRepository.findByWarehouse(wh, pageable);
        }
        if (keyword != null) {
            return itemRepository.findByKeyword(keyword, pageable);
        }
        return itemRepository.findAll(pageable);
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
        return adjustQty(id, delta, null);
    }

    public Item adjustQty(Long id, BigDecimal delta, Long expectedVersion) {
        if (delta == null || delta.compareTo(BigDecimal.ZERO) == 0) {
            throw new IllegalArgumentException("delta must not be zero");
        }

        for (int attempt = 1; attempt <= MAX_RETRIES; attempt++) {
            try {
                Item updated = itemStockTxService.adjustQtyOnce(id, delta);
                if (expectedVersion != null && updated.getVersion() != null
                        && !expectedVersion.equals(updated.getVersion() - 1)) {
                    throw new ObjectOptimisticLockingFailureException(Item.class, id);
                }
                return updated;
            } catch (ObjectOptimisticLockingFailureException ex) {
                if (expectedVersion != null || attempt == MAX_RETRIES) {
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

    private Sort parseSort(String sortParam) {
        if (sortParam == null || sortParam.isBlank()) {
            return Sort.by(Sort.Order.desc("updatedAt"), Sort.Order.desc("id"));
        }
        String[] parts = sortParam.split(",", 2);
        String field = SORT_FIELDS.getOrDefault(parts[0].trim(), "updatedAt");
        Sort.Direction dir = (parts.length > 1 && "asc".equalsIgnoreCase(parts[1].trim()))
                ? Sort.Direction.ASC
                : Sort.Direction.DESC;

        Sort primary = Sort.by(dir, field);
        return "id".equals(field) ? primary : primary.and(Sort.by(Sort.Direction.DESC, "id"));
    }

    private void sleepQuietly(long millis) {
        try {
            Thread.sleep(millis);
        } catch (InterruptedException ie) {
            Thread.currentThread().interrupt();
        }
    }
}