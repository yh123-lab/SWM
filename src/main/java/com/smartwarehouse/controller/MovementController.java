package com.smartwarehouse.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.entity.StockMovement;
import com.smartwarehouse.service.StockMovementService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 库存流水 Controller
 */
@RestController
@RequestMapping("/api/movement")
public class MovementController {

    @Autowired
    private StockMovementService stockMovementService;

    @GetMapping("/page")
    public Result<Page<StockMovement>> page(@RequestParam(defaultValue = "1") int pageNum,
                                            @RequestParam(defaultValue = "10") int pageSize,
                                            @RequestParam(required = false) String skuCode,
                                            @RequestParam(required = false) String bizType) {
        return Result.success(stockMovementService.pageMovements(pageNum, pageSize, skuCode, bizType));
    }

    @GetMapping("/by-biz/{bizNo}")
    public Result<List<StockMovement>> byBizNo(@PathVariable String bizNo) {
        return Result.success(stockMovementService.listByBizNo(bizNo));
    }
}