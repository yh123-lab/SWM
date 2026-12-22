package com.smartwarehouse.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwarehouse.entity.StockMovement;

import java.util.List;

/**
 * 库存流水 Service
 */
public interface StockMovementService extends IService<StockMovement> {

    /**
     * 记录一次库存变化
     */
    StockMovement record(String skuCode, String bizType, String bizNo, int changeQty,
                         int beforeQty, int afterQty, String operator, String remark);

    /**
     * 分页查询流水
     */
    Page<StockMovement> pageMovements(int pageNum, int pageSize, String skuCode, String bizType);

    /**
     * 按单号查询流水（盘点/出入库单据追溯）
     */
    List<StockMovement> listByBizNo(String bizNo);
}