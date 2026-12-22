package com.smartwarehouse.vo;

import lombok.Data;

import java.util.ArrayList;
import java.util.List;

/**
 * 运营看板数据
 */
@Data
public class DashboardVO {

    private long productCount;
    private long inventoryQty;
    private long lockedQty;
    private long availableQty;
    private long lowStockCount;
    private long unhandledAlertCount;
    private long todayInbound;
    private long todayOutbound;
    private long weekInbound;
    private long weekOutbound;

    private List<LowStockRow> lowStocks = new ArrayList<>();
    private List<TrendRow> trend = new ArrayList<>();

    @Data
    public static class LowStockRow {
        private String skuCode;
        private String productName;
        private Integer available;
        private Integer minStock;
    }

    @Data
    public static class TrendRow {
        /** yyyy-MM-dd */
        private String day;
        private long inbound;
        private long outbound;
    }
}