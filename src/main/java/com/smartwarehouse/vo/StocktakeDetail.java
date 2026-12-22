package com.smartwarehouse.vo;

import com.smartwarehouse.entity.StocktakeOrder;
import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 盘点单详情：单头 + 明细（带商品名称）
 */
@Data
public class StocktakeDetail {

    private StocktakeOrder order;

    private List<Item> items = new ArrayList<>();

    /** 有差异的明细条数 */
    private int diffCount;

    @Data
    public static class Item {
        private Long id;
        private String skuCode;
        private String productName;
        private Integer bookQty;
        private Integer actualQty;
        private Integer diffQty;
    }
}