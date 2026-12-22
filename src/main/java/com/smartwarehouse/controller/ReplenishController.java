package com.smartwarehouse.controller;

import com.smartwarehouse.common.CurrentUser;
import com.smartwarehouse.common.RequireRole;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.entity.StockOrder;
import com.smartwarehouse.service.ReplenishService;
import com.smartwarehouse.vo.ReplenishSuggestion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * 补货 Controller
 */
@RestController
@RequestMapping("/api/replenish")
public class ReplenishController {

    @Autowired
    private ReplenishService replenishService;

    @GetMapping("/suggestions")
    public Result<List<ReplenishSuggestion>> suggestions() {
        return Result.success(replenishService.suggestions());
    }

    @PostMapping("/inbound")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<StockOrder> inbound(@RequestParam String skuCode,
                                      @RequestParam int quantity,
                                      @RequestParam(required = false) String remark,
                                      HttpSession session) {
        return Result.success(replenishService.createInbound(
                skuCode, quantity, CurrentUser.name(session), remark));
    }
}