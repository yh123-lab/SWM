package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwarehouse.common.BusinessException;
import com.smartwarehouse.entity.Inventory;
import com.smartwarehouse.entity.Product;
import com.smartwarehouse.entity.StocktakeItem;
import com.smartwarehouse.entity.StocktakeOrder;
import com.smartwarehouse.mapper.StocktakeItemMapper;
import com.smartwarehouse.mapper.StocktakeOrderMapper;
import com.smartwarehouse.service.InventoryService;
import com.smartwarehouse.service.ProductService;
import com.smartwarehouse.service.StocktakeService;
import com.smartwarehouse.vo.StocktakeDetail;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 盘点 Service 实现。
 *
 * <p>业务规则：新建盘点单时按当前库存生成账面快照；提交时按"实盘 - 账面"的差异
 * 逐条调整库存（盘盈 CHECK_GAIN / 盘亏 CHECK_LOSS）并写流水，整个提交在一个事务内完成，
 * 任一条调整失败则全部回滚。</p>
 */
@Service
public class StocktakeServiceImpl extends ServiceImpl<StocktakeOrderMapper, StocktakeOrder>
        implements StocktakeService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private StocktakeItemMapper stocktakeItemMapper;

    @Autowired
    private InventoryService inventoryService;

    @Autowired
    private ProductService productService;

    @Override
    @Transactional
    public StocktakeOrder create(String operator, Long warehouseId, String remark) {
        List<Inventory> inventories = inventoryService.listAll();
        if (warehouseId != null && warehouseId > 0) {
            inventories.removeIf(inv -> !warehouseId.equals(inv.getWarehouseId()));
        }
        if (inventories.isEmpty()) {
            throw new BusinessException("当前没有可盘点的库存记录");
        }
        StocktakeOrder order = new StocktakeOrder();
        order.setTakeNo(generateTakeNo());
        order.setWarehouseId(warehouseId == null || warehouseId <= 0 ? 0L : warehouseId);
        order.setStatus("DRAFT");
        order.setOperator(StringUtils.hasText(operator) ? operator : "system");
        order.setRemark(remark == null ? "" : remark);
        save(order);

        for (Inventory inventory : inventories) {
            StocktakeItem item = new StocktakeItem();
            item.setTakeNo(order.getTakeNo());
            item.setSkuCode(inventory.getSkuCode());
            item.setBookQty(inventory.getQuantity());
            item.setActualQty(inventory.getQuantity());
            item.setDiffQty(0);
            stocktakeItemMapper.insert(item);
        }
        return order;
    }

    @Override
    public StocktakeDetail detail(String takeNo) {
        StocktakeOrder order = getOne(new LambdaQueryWrapper<StocktakeOrder>()
                .eq(StocktakeOrder::getTakeNo, takeNo));
        if (order == null) {
            throw new BusinessException("盘点单不存在：" + takeNo);
        }
        List<StocktakeItem> items = stocktakeItemMapper.selectList(new LambdaQueryWrapper<StocktakeItem>()
                .eq(StocktakeItem::getTakeNo, takeNo)
                .orderByAsc(StocktakeItem::getSkuCode));
        Map<String, String> nameMap = new HashMap<>();
        for (Product product : productService.listAll()) {
            nameMap.put(product.getSkuCode(), product.getProductName());
        }
        StocktakeDetail detail = new StocktakeDetail();
        detail.setOrder(order);
        int diffCount = 0;
        for (StocktakeItem item : items) {
            StocktakeDetail.Item row = new StocktakeDetail.Item();
            row.setId(item.getId());
            row.setSkuCode(item.getSkuCode());
            row.setProductName(nameMap.getOrDefault(item.getSkuCode(), "-"));
            row.setBookQty(item.getBookQty());
            row.setActualQty(item.getActualQty());
            row.setDiffQty(item.getDiffQty());
            if (item.getDiffQty() != null && item.getDiffQty() != 0) {
                diffCount++;
            }
            detail.getItems().add(row);
        }
        detail.setDiffCount(diffCount);
        return detail;
    }

    @Override
    public void saveItem(String takeNo, Long itemId, int actualQty) {
        if (actualQty < 0) {
            throw new BusinessException("实盘数量不能为负数");
        }
        StocktakeOrder order = getOne(new LambdaQueryWrapper<StocktakeOrder>()
                .eq(StocktakeOrder::getTakeNo, takeNo));
        if (order == null) {
            throw new BusinessException("盘点单不存在：" + takeNo);
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("盘点单已提交，不能再修改");
        }
        StocktakeItem item = stocktakeItemMapper.selectById(itemId);
        if (item == null || !takeNo.equals(item.getTakeNo())) {
            throw new BusinessException("盘点明细不属于该盘点单");
        }
        item.setActualQty(actualQty);
        item.setDiffQty(actualQty - item.getBookQty());
        stocktakeItemMapper.updateById(item);
    }

    @Override
    @Transactional
    public StocktakeDetail submit(String takeNo, String operator) {
        StocktakeOrder order = getOne(new LambdaQueryWrapper<StocktakeOrder>()
                .eq(StocktakeOrder::getTakeNo, takeNo));
        if (order == null) {
            throw new BusinessException("盘点单不存在：" + takeNo);
        }
        if (!"DRAFT".equals(order.getStatus())) {
            throw new BusinessException("该盘点单已提交，请勿重复操作");
        }
        List<StocktakeItem> items = stocktakeItemMapper.selectList(new LambdaQueryWrapper<StocktakeItem>()
                .eq(StocktakeItem::getTakeNo, takeNo));
        if (items.isEmpty()) {
            throw new BusinessException("盘点单没有明细，无法提交");
        }
        String op = StringUtils.hasText(operator) ? operator : order.getOperator();
        for (StocktakeItem item : items) {
            int diff = item.getDiffQty() == null ? 0 : item.getDiffQty();
            if (diff != 0) {
                inventoryService.applyChange(item.getSkuCode(), diff,
                        diff > 0 ? "CHECK_GAIN" : "CHECK_LOSS", takeNo, op, "盘点差异调整");
            }
            // 更新最后盘点时间
            Inventory inventory = inventoryService.getOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getSkuCode, item.getSkuCode()));
            if (inventory != null) {
                inventory.setLastCheckTime(LocalDateTime.now());
                inventoryService.updateById(inventory);
            }
        }
        order.setStatus("SUBMITTED");
        order.setSubmitTime(LocalDateTime.now());
        updateById(order);
        return detail(takeNo);
    }

    @Override
    public Page<StocktakeOrder> pageOrders(int pageNum, int pageSize, String status) {
        LambdaQueryWrapper<StocktakeOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(status)) {
            wrapper.eq(StocktakeOrder::getStatus, status.trim());
        }
        wrapper.orderByDesc(StocktakeOrder::getId);
        return page(new Page<>(pageNum, pageSize), wrapper);
    }

    private String generateTakeNo() {
        return "PD" + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%03d", ThreadLocalRandom.current().nextInt(1000));
    }
}
