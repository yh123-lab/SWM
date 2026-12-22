package com.smartwarehouse.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartwarehouse.common.CurrentUser;
import com.smartwarehouse.common.RequireRole;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.dto.StocktakeItemRequest;
import com.smartwarehouse.entity.StocktakeOrder;
import com.smartwarehouse.service.StocktakeService;
import com.smartwarehouse.vo.StocktakeDetail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import javax.validation.Valid;

/**
 * 盘点 Controller
 */
@RestController
@RequestMapping("/api/stocktake")
public class StocktakeController {

    @Autowired
    private StocktakeService stocktakeService;

    @PostMapping
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<StocktakeOrder> create(@RequestParam(required = false) Long warehouseId,
                                         @RequestParam(required = false) String remark,
                                         HttpSession session) {
        return Result.success(stocktakeService.create(CurrentUser.name(session), warehouseId, remark));
    }

    @GetMapping("/page")
    public Result<Page<StocktakeOrder>> page(@RequestParam(defaultValue = "1") int pageNum,
                                             @RequestParam(defaultValue = "10") int pageSize,
                                             @RequestParam(required = false) String status) {
        return Result.success(stocktakeService.pageOrders(pageNum, pageSize, status));
    }

    @GetMapping("/{takeNo}")
    public Result<StocktakeDetail> detail(@PathVariable String takeNo) {
        return Result.success(stocktakeService.detail(takeNo));
    }

    @PutMapping("/{takeNo}/item")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<Void> saveItem(@PathVariable String takeNo,
                                 @Valid @RequestBody StocktakeItemRequest request) {
        stocktakeService.saveItem(takeNo, request.getItemId(), request.getActualQty());
        return Result.success();
    }

    @PostMapping("/{takeNo}/submit")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<StocktakeDetail> submit(@PathVariable String takeNo, HttpSession session) {
        return Result.success(stocktakeService.submit(takeNo, CurrentUser.name(session)));
    }
}