package com.example.wms.service;

import com.example.wms.entity.Item;
import com.example.wms.repository.ItemRepository;
import java.math.BigDecimal;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ItemStockTxService {

    private final ItemRepository itemRepository;

    public ItemStockTxService(ItemRepository itemRepository) {
        this.itemRepository = itemRepository;
    }

    @Transactional
    public Item adjustQtyOnce(Long id, BigDecimal delta) {
        Item item = itemRepository.findById(id)
                .orElseThrow(() -> new IllegalArgumentException("item not found: " + id));

        BigDecimal nextQty = item.getQty().add(delta);
        if (nextQty.compareTo(BigDecimal.ZERO) < 0) {
            throw new IllegalArgumentException("insufficient stock");
        }

        item.setQty(nextQty);
        return itemRepository.saveAndFlush(item);
    }
}