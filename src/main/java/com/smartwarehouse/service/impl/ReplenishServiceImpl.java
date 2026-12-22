package com.smartwarehouse.service.impl;

import com.smartwarehouse.common.BusinessException;
import com.smartwarehouse.entity.Inventory;
import com.smartwarehouse.entity.Product;
import com.smartwarehouse.entity.StockOrder;
import com.smartwarehouse.service.InventoryService;
import com.smartwarehouse.service.ProductService;
import com.smartwarehouse.service.ReplenishService;
import com.smartwarehouse.service.StockOrderService;
import com.smartwarehouse.vo.ReplenishSuggestion;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 补货 Service 实现。
 *
 * <p>补货量口径：可用库存低于安全库存（{@code min_stock}）时，补到最高库存
 * （{@code max_stock}）为止；未设置最高库存的商品补到安全库存的 2 倍。
 * 建议只是计算值，不落库，避免"建议表"与实际库存产生第二份真相。</p>
 */
@Service
public class ReplenishServiceImpl implements ReplenishService {

    @Autowired
    private ProductService productService;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private StockOrderService stockOrderService;

    @Override
    public List<ReplenishSuggestion> suggestions() {
        Map<String, Inventory> inventoryMap = new HashMap<>();
        for (Inventory inventory : inventoryService.listAll()) {
            inventoryMap.put(inventory.getSkuCode(), inventory);
        }
        List<ReplenishSuggestion> result = new ArrayList<>();
        for (Product product : productService.listAll()) {
            if (product.getMinStock() == null || product.getMinStock() <= 0) {
                continue;
            }
            Inventory inventory = inventoryMap.get(product.getSkuCode());
            int quantity = inventory == null || inventory.getQuantity() == null ? 0 : inventory.getQuantity();
            int locked = inventory == null || inventory.getLockedQuantity() == null ? 0 : inventory.getLockedQuantity();
            int available = quantity - locked;
            if (available >= product.getMinStock()) {
                continue;
            }
            int target = (product.getMaxStock() != null && product.getMaxStock() > product.getMinStock())
                    ? product.getMaxStock()
                    : product.getMinStock() * 2;
            ReplenishSuggestion suggestion = new ReplenishSuggestion();
            suggestion.setSkuCode(product.getSkuCode());
            suggestion.setProductName(product.getProductName());
            suggestion.setAvailable(available);
            suggestion.setMinStock(product.getMinStock());
            suggestion.setMaxStock(product.getMaxStock());
            suggestion.setSuggestQty(target - available);
            suggestion.setLevel(levelOf(available, product.getMinStock()));
            result.add(suggestion);
        }
        // 越缺越靠前
        result.sort(Comparator.comparingDouble(s -> (double) s.getAvailable() / Math.max(1, s.getMinStock())));
        return result;
    }

    @Override
    public StockOrder createInbound(String skuCode, int quantity, String operator, String remark) {
        if (quantity <= 0) {
            throw new BusinessException("补货数量必须大于 0");
        }
        StockOrder order = new StockOrder();
        order.setSkuCode(skuCode);
        order.setQuantity(quantity);
        order.setOperator(operator);
        order.setRemark((remark == null || remark.isEmpty()) ? "补货建议自动生成" : remark);
        stockOrderService.createInbound(order);
        return order;
    }

    private String levelOf(int available, int minStock) {
        double ratio = (double) available / minStock;
        if (ratio <= 0.3) {
            return "CRITICAL";
        }
        if (ratio <= 0.6) {
            return "WARNING";
        }
        return "NOTICE";
    }
}
