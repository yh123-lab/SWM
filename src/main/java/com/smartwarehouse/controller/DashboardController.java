package com.smartwarehouse.controller;

import com.smartwarehouse.common.Result;
import com.smartwarehouse.service.DashboardService;
import com.smartwarehouse.vo.DashboardVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 运营看板 Controller
 */
@RestController
@RequestMapping("/api/dashboard")
public class DashboardController {

    @Autowired
    private DashboardService dashboardService;

    @GetMapping("/overview")
    public Result<DashboardVO> overview() {
        return Result.success(dashboardService.overview());
    }
}