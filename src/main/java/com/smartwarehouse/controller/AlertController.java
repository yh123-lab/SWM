package com.smartwarehouse.controller;

import com.smartwarehouse.common.CurrentUser;
import com.smartwarehouse.common.RequireRole;
import com.smartwarehouse.common.Result;
import com.smartwarehouse.entity.AlertRecord;
import com.smartwarehouse.service.AlertService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import javax.servlet.http.HttpSession;
import java.util.List;

/**
 * 预警管理 Controller
 */
@RestController
@RequestMapping("/api/alert")
public class AlertController {

    @Autowired
    private AlertService alertService;

    @PostMapping("/scan")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<List<AlertRecord>> scan() {
        return Result.success(alertService.scanLowStock());
    }

    @GetMapping("/unhandled")
    public Result<List<AlertRecord>> unhandled() {
        return Result.success(alertService.listUnhandled());
    }

    @PutMapping("/{id}/handle")
    @RequireRole({"ADMIN", "OPERATOR"})
    public Result<Void> handle(@PathVariable Long id, HttpSession session) {
        alertService.handle(id, CurrentUser.name(session));
        return Result.success();
    }
}