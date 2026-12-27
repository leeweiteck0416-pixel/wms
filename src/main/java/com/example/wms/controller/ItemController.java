package com.example.wms.controller;

import com.example.wms.entity.Item;
import com.example.wms.service.ItemService;
import java.math.BigDecimal;
import java.util.List;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

@CrossOrigin(origins = "${app.cors.allowed-origins:http://localhost:3000}")
@RestController
@RequestMapping("/api/items")
public class ItemController {

    private final ItemService itemService;

    public ItemController(ItemService itemService) {
        this.itemService = itemService;
    }

    public record CreateItemRequest(String sku, String name, BigDecimal qty, String warehouse) {}
    public record AdjustQtyRequest(BigDecimal delta) {}

    @GetMapping
    public List<Item> list(@RequestParam(required = false) String warehouse) {
        return itemService.findAll(warehouse);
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
        return itemService.adjustQty(id, req.delta());
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void delete(@PathVariable Long id) {
        itemService.delete(id);
    }
}