package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.smartwarehouse.entity.Inventory;
import com.smartwarehouse.entity.Product;
import com.smartwarehouse.entity.StockOrder;
import com.smartwarehouse.service.AlertService;
import com.smartwarehouse.service.DashboardService;
import com.smartwarehouse.service.InventoryService;
import com.smartwarehouse.service.ProductService;
import com.smartwarehouse.service.StockOrderService;
import com.smartwarehouse.vo.DashboardVO;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;
import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

/**
 * 运营看板 Service 实现。
 *
 * <p>看板数据全部实时聚合，不做物化表，避免出现"看板与真实库存不一致"。
 * 7 日趋势按单据的创建时间归日统计。</p>
 */
@Service
public class DashboardServiceImpl implements DashboardService {

    @Autowired
    private ProductService productService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private AlertService alertService;

    @Autowired
    private StockOrderService stockOrderService;

    @Override
    public DashboardVO overview() {
        DashboardVO vo = new DashboardVO();

        List<Product> products = productService.listAll();
        vo.setProductCount(products.size());
        Map<String, Product> productMap = new HashMap<>();
        for (Product product : products) {
            productMap.put(product.getSkuCode(), product);
        }

        List<Inventory> inventories = inventoryService.listAll();
        long quantity = 0;
        long locked = 0;
        for (Inventory inventory : inventories) {
            quantity += inventory.getQuantity() == null ? 0 : inventory.getQuantity();
            locked += inventory.getLockedQuantity() == null ? 0 : inventory.getLockedQuantity();
        }
        vo.setInventoryQty(quantity);
        vo.setLockedQty(locked);
        vo.setAvailableQty(quantity - locked);

        long lowStockCount = 0;
        for (Inventory inventory : inventories) {
            Product product = productMap.get(inventory.getSkuCode());
            if (product == null || product.getMinStock() == null || product.getMinStock() <= 0) {
                continue;
            }
            int available = (inventory.getQuantity() == null ? 0 : inventory.getQuantity())
                    - (inventory.getLockedQuantity() == null ? 0 : inventory.getLockedQuantity());
            if (available < product.getMinStock()) {
                lowStockCount++;
                DashboardVO.LowStockRow row = new DashboardVO.LowStockRow();
                row.setSkuCode(product.getSkuCode());
                row.setProductName(product.getProductName());
                row.setAvailable(available);
                row.setMinStock(product.getMinStock());
                vo.getLowStocks().add(row);
            }
        }
        vo.setLowStockCount(lowStockCount);
        vo.setUnhandledAlertCount(alertService.listUnhandled().size());

        LocalDate today = LocalDate.now();
        LocalDate weekStart = today.minusDays(6);
        List<StockOrder> orders = stockOrderService.list(new LambdaQueryWrapper<StockOrder>()
                .ge(StockOrder::getCreateTime, weekStart.atStartOfDay()));

        Map<String, long[]> byDay = new LinkedHashMap<>();
        for (int i = 0; i < 7; i++) {
            byDay.put(weekStart.plusDays(i).toString(), new long[]{0L, 0L});
        }
        long todayIn = 0;
        long todayOut = 0;
        long weekIn = 0;
        long weekOut = 0;
        for (StockOrder order : orders) {
            if (order.getCreateTime() == null) {
                continue;
            }
            LocalDate day = order.getCreateTime().toLocalDate();
            long qty = order.getQuantity() == null ? 0 : order.getQuantity();
            boolean inbound = "IN".equals(order.getOrderType());
            boolean outbound = "OUT".equals(order.getOrderType());
            // 盘点调整（CHECK）属于账实校准，不计入出入库业务量，避免统计口径失真
            if (!inbound && !outbound) {
                continue;
            }
            if (inbound) {
                weekIn += qty;
                if (day.equals(today)) {
                    todayIn += qty;
                }
            } else {
                weekOut += qty;
                if (day.equals(today)) {
                    todayOut += qty;
                }
            }
            long[] cell = byDay.get(day.toString());
            if (cell != null) {
                if (inbound) {
                    cell[0] += qty;
                } else {
                    cell[1] += qty;
                }
            }
        }
        vo.setTodayInbound(todayIn);
        vo.setTodayOutbound(todayOut);
        vo.setWeekInbound(weekIn);
        vo.setWeekOutbound(weekOut);
        for (Map.Entry<String, long[]> entry : byDay.entrySet()) {
            DashboardVO.TrendRow row = new DashboardVO.TrendRow();
            row.setDay(entry.getKey());
            row.setInbound(entry.getValue()[0]);
            row.setOutbound(entry.getValue()[1]);
            vo.getTrend().add(row);
        }
        return vo;
    }
}
