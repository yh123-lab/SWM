package com.smartwarehouse.controller;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.smartwarehouse.common.CurrentUser;
import com.smartwarehouse.common.RequireRole;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.entity.StockOrder;
import com.smartwarehouse.service.StockOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;

/**
 * 出入库管理 Controller
 */
@RestController
@RequestMapping("/api/stock")
public class StockOrderController {

    @Autowired
    private StockOrderService stockOrderService;

    @PostMapping("/inbound")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<StockOrder> createInbound(@RequestBody StockOrder order, HttpSession session) {
        fillOperator(order, session);
        stockOrderService.createInbound(order);
        return Result.success(order);
    }

    @PostMapping("/outbound")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<StockOrder> createOutbound(@RequestBody StockOrder order, HttpSession session) {
        fillOperator(order, session);
        stockOrderService.createOutbound(order);
        return Result.success(order);
    }

    @GetMapping("/page")
    public Result<Page<StockOrder>> page(@RequestParam(defaultValue = "1") int pageNum,
                                         @RequestParam(defaultValue = "10") int pageSize,
                                         @RequestParam(required = false) String orderType) {
        return Result.success(stockOrderService.pageOrders(pageNum, pageSize, orderType));
    }

    /** 操作人默认取当前登录用户，避免前端随意伪造 */
    private void fillOperator(StockOrder order, HttpSession session) {
        if (order == null) {
            return;
        }
        if (!StringUtils.hasText(order.getOperator())) {
            order.setOperator(CurrentUser.name(session));
        }
    }
}