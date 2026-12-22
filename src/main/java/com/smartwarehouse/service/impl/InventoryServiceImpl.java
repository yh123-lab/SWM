package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwarehouse.common.BusinessException;
import com.smartwarehouse.entity.Inventory;
import com.smartwarehouse.entity.Product;
import com.smartwarehouse.entity.StockMovement;
import com.smartwarehouse.mapper.InventoryMapper;
import com.smartwarehouse.mapper.ProductMapper;
import com.smartwarehouse.service.InventoryService;
import com.smartwarehouse.service.StockMovementService;
import com.smartwarehouse.vo.InventoryView;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

/**
 * 库存 Service 实现。
 *
 * <p>设计要点：库存数量的写操作全部收敛到 {@link #applyChange}，再由它统一写流水，
 * 避免"改了库存忘了记流水"这类数据不一致问题。</p>
 */
@Service
public class InventoryServiceImpl extends ServiceImpl<InventoryMapper, Inventory> implements InventoryService {

    @Autowired
    private StockMovementService stockMovementService;

    @Autowired
    private ProductMapper productMapper;

    @Override
    @Transactional
    public boolean lockStock(String skuCode, int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("锁定数量必须大于 0");
        }
        Inventory inventory = requireInventory(skuCode);
        int locked = nvl(inventory.getLockedQuantity());
        int available = inventory.getQuantity() - locked;
        if (available < quantity) {
            throw new BusinessException(String.format("可用库存不足：可用 %d，申请锁定 %d", available, quantity));
        }
        inventory.setLockedQuantity(locked + quantity);
        if (!updateById(inventory)) {
            throw new BusinessException(409, "库存已被其他操作修改，请刷新后重试");
        }
        return true;
    }

    @Override
    @Transactional
    public boolean unlockStock(String skuCode, int quantity) {
        if (quantity <= 0) {
            throw new BusinessException("释放数量必须大于 0");
        }
        Inventory inventory = requireInventory(skuCode);
        int locked = nvl(inventory.getLockedQuantity());
        if (locked < quantity) {
            throw new BusinessException(String.format("释放数量超过锁定数量：锁定 %d，申请释放 %d", locked, quantity));
        }
        inventory.setLockedQuantity(locked - quantity);
        if (!updateById(inventory)) {
            throw new BusinessException(409, "库存已被其他操作修改，请刷新后重试");
        }
        return true;
    }

    @Override
    public Integer getAvailableQuantity(String skuCode) {
        Inventory inventory = getOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getSkuCode, skuCode));
        if (inventory == null) {
            return 0;
        }
        return inventory.getQuantity() - nvl(inventory.getLockedQuantity());
    }

    @Override
    @Transactional
    public StockMovement applyChange(String skuCode, int delta, String bizType, String bizNo,
                                     String operator, String remark) {
        if (delta == 0) {
            throw new BusinessException("库存变化数量不能为 0");
        }
        Inventory inventory = requireInventory(skuCode);
        int before = inventory.getQuantity();
        int locked = nvl(inventory.getLockedQuantity());
        int after = before + delta;
        if (after < locked) {
            throw new BusinessException(String.format(
                    "可用库存不足：可用 %d，本次需要 %d", before - locked, -delta));
        }
        inventory.setQuantity(after);
        // 乐观锁：version 不匹配时 updateById 返回 false
        if (!updateById(inventory)) {
            throw new BusinessException(409, "库存同时被其他操作修改，请重试");
        }
        return stockMovementService.record(skuCode, bizType, bizNo, delta, before, after, operator, remark);
    }

    @Override
    public List<Inventory> listAll() {
        return list(new LambdaQueryWrapper<Inventory>().orderByAsc(Inventory::getSkuCode));
    }

    @Override
    public List<InventoryView> listViews() {
        Map<String, Product> productMap = new HashMap<>();
        for (Product product : productMapper.selectList(null)) {
            productMap.put(product.getSkuCode(), product);
        }
        List<InventoryView> views = new ArrayList<>();
        for (Inventory inventory : listAll()) {
            Product product = productMap.get(inventory.getSkuCode());
            InventoryView view = new InventoryView();
            view.setSkuCode(inventory.getSkuCode());
            view.setProductName(product == null ? "-" : product.getProductName());
            view.setWarehouseId(inventory.getWarehouseId());
            view.setShelfCode(inventory.getShelfCode());
            view.setQuantity(inventory.getQuantity());
            view.setLockedQuantity(inventory.getLockedQuantity());
            view.setAvailable(inventory.getQuantity() - nvl(inventory.getLockedQuantity()));
            view.setMinStock(product == null ? 0 : product.getMinStock());
            view.setMaxStock(product == null ? 0 : product.getMaxStock());
            view.setLastCheckTime(inventory.getLastCheckTime());
            views.add(view);
        }
        return views;
    }

    private Inventory requireInventory(String skuCode) {
        Inventory inventory = getOne(new LambdaQueryWrapper<Inventory>()
                .eq(Inventory::getSkuCode, skuCode));
        if (inventory == null) {
            throw new BusinessException("SKU 不存在或未建立库存记录：" + skuCode);
        }
        return inventory;
    }

    private int nvl(Integer value) {
        return value == null ? 0 : value;
    }
}
