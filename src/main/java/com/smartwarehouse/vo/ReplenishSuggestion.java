package com.smartwarehouse.vo;

import lombok.Data;

/**
 * 补货建议：可用库存低于安全库存时给出建议补货量
 */
@Data
public class ReplenishSuggestion {

    private String skuCode;
    private String productName;
    /** 可用库存 = 实际 - 锁定 */
    private Integer available;
    /** 最低库存阈值（安全库存） */
    private Integer minStock;
    /** 最高库存阈值（补货上限） */
    private Integer maxStock;
    /** 建议补货量 */
    private Integer suggestQty;
    /** 紧急程度 CRITICAL / WARNING / NOTICE */
    private String level;
}