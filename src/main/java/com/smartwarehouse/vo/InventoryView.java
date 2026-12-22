package com.smartwarehouse.vo;

import lombok.Data;

import java.time.LocalDateTime;

/**
 * 库存列表视图：把商品名称、阈值与可用量拼在一行，减少前端 N+1 请求。
 */
@Data
public class InventoryView {

    private String skuCode;
    private String productName;
    private Long warehouseId;
    private String shelfCode;
    /** 实际库存 */
    private Integer quantity;
    /** 锁定库存 */
    private Integer lockedQuantity;
    /** 可用库存 = 实际 - 锁定 */
    private Integer available;
    private Integer minStock;
    private Integer maxStock;
    private LocalDateTime lastCheckTime;
}
