package com.smartwarehouse.controller;

import com.smartwarehouse.common.RequireRole;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.service.InventoryService;
import com.smartwarehouse.vo.InventoryView;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 库存管理 Controller
 */
@RestController
@RequestMapping("/api/inventory")
public class InventoryController {

    @Autowired
    private InventoryService inventoryService;

    @GetMapping("/list")
    public Result<List<InventoryView>> list() {
        return Result.success(inventoryService.listViews());
    }

    @GetMapping("/available/{skuCode}")
    public Result<Integer> getAvailable(@PathVariable String skuCode) {
        return Result.success(inventoryService.getAvailableQuantity(skuCode));
    }

    @PostMapping("/lock")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<Boolean> lock(@RequestParam String skuCode, @RequestParam int quantity) {
        return Result.success(inventoryService.lockStock(skuCode, quantity));
    }

    @PostMapping("/unlock")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<Boolean> unlock(@RequestParam String skuCode, @RequestParam int quantity) {
        return Result.success(inventoryService.unlockStock(skuCode, quantity));
    }
}