package com.example.wms.controller;

import com.example.wms.entity.Item;
import com.example.wms.service.ItemService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.data.domain.Page;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    public record CreateItemRequest(String sku, String name, BigDecimal qty, String warehouse) {}
    public record AdjustQtyRequest(BigDecimal delta, Long version) {}

    public record PageResponse<T>(
            List<T> items,
            int page,
            int size,
            long totalElements,
            int totalPages
    ) {
        public static <T> PageResponse<T> from(Page<T> p) {
            return new PageResponse<>(
                    p.getContent(),
                    p.getNumber(),
                    p.getSize(),
                    p.getTotalElements(),
                    p.getTotalPages()
            );
        }
    }

    @GetMapping
    public PageResponse<Item> list(
            @RequestParam(required = false) String warehouse,
            @RequestParam(required = false) String q,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "updatedAt,desc") String sort
    ) {
        int safePage = Math.max(page, 0);
        int safeSize = Math.min(Math.max(size, 1), 100);
        return PageResponse.from(itemService.findPage(warehouse, q, safePage, safeSize, sort));
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public Item create(@RequestBody CreateItemRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("request body is required");
        }
        return itemService.create(req.sku(), req.name(), req.qty(), req.warehouse());
    }

    @PatchMapping("/{id}/qty")
    public Item adjustQty(@PathVariable Long id, @RequestBody AdjustQtyRequest req) {
        if (req == null) {
            throw new IllegalArgumentException("request body is required");
        }
        return itemService.adjustQty(id, req.delta(), req.version());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        itemService.delete(id);
    }
}