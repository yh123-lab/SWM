package com.smartwarehouse.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwarehouse.entity.Inventory;
import com.smartwarehouse.entity.StockMovement;
import com.smartwarehouse.vo.InventoryView;

import java.util.List;

/**
 * 库存 Service：库存数量的唯一写入口
 */
public interface InventoryService extends IService<Inventory> {

    /**
     * 锁定库存（防止超卖）
     */
    boolean lockStock(String skuCode, int quantity);

    /**
     * 释放锁定库存
     */
    boolean unlockStock(String skuCode, int quantity);

    /**
     * 获取可用库存 = 实际库存 - 锁定库存
     */
    Integer getAvailableQuantity(String skuCode);

    /**
     * 变更库存并写流水（入库、出库、盘盈、盘亏统一走这里）
     *
     * @param delta 变化量，正数增加、负数减少
     */
    StockMovement applyChange(String skuCode, int delta, String bizType, String bizNo,
                              String operator, String remark);

    /**
     * 全部库存（看板、盘点取数用）
     */
    List<Inventory> listAll();

    /**
     * 库存列表视图（含商品名称与阈值）
     */
    List<InventoryView> listViews();
}