package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwarehouse.common.BusinessException;
import com.smartwarehouse.entity.StockOrder;
import com.smartwarehouse.mapper.StockOrderMapper;
import com.smartwarehouse.service.InventoryService;
import com.smartwarehouse.service.StockOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.concurrent.ThreadLocalRandom;

/**
 * 出入库 Service 实现。
 *
 * <p>重构要点：原实现用 boolean 返回值表达"成功/失败"，控制层无法区分"SKU 不存在"
 * 与"库存不足"；现在统一抛 {@link BusinessException}，并把库存变更 + 流水 + 单据
 * 放进同一个事务，任一环节失败整体回滚。</p>
 */
@Service
public class StockOrderServiceImpl extends ServiceImpl<StockOrderMapper, StockOrder> implements StockOrderService {

    private static final DateTimeFormatter NO_FORMAT = DateTimeFormatter.ofPattern("yyyyMMddHHmmss");

    @Autowired
    private InventoryService inventoryService;

    @Override
    @Transactional
    public boolean createInbound(StockOrder order) {
        validate(order);
        String orderNo = generateOrderNo("IN");
        order.setOrderNo(orderNo);
        order.setOrderType("IN");
        order.setStatus("COMPLETED");
        order.setOperator(normalizeOperator(order.getOperator()));
        inventoryService.applyChange(order.getSkuCode(), order.getQuantity(), "IN", orderNo,
                order.getOperator(), order.getRemark());
        if (!save(order)) {
            throw new BusinessException(500, "入库单保存失败");
        }
        return true;
    }

    @Override
    @Transactional
    public boolean createOutbound(StockOrder order) {
        validate(order);
        String orderNo = generateOrderNo("OUT");
        order.setOrderNo(orderNo);
        order.setOrderType("OUT");
        order.setStatus("COMPLETED");
        order.setOperator(normalizeOperator(order.getOperator()));
        // 出库前先判断可用库存，给出可读的失败原因；真正扣减仍在 applyChange 内校验
        int available = inventoryService.getAvailableQuantity(order.getSkuCode());
        if (available < order.getQuantity()) {
            throw new BusinessException(String.format(
                    "可用库存不足：可用 %d，本次出库 %d", available, order.getQuantity()));
        }
        inventoryService.applyChange(order.getSkuCode(), -order.getQuantity(), "OUT", orderNo,
                order.getOperator(), order.getRemark());
        if (!save(order)) {
            throw new BusinessException(500, "出库单保存失败");
        }
        return true;
    }

    @Override
    public Page<StockOrder> pageOrders(int pageNum, int pageSize, String orderType) {
        LambdaQueryWrapper<StockOrder> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(orderType)) {
            wrapper.eq(StockOrder::getOrderType, orderType.trim());
        }
        wrapper.orderByDesc(StockOrder::getId);
        return page(new Page<>(pageNum, pageSize), wrapper);
    }

    private void validate(StockOrder order) {
        if (order == null) {
            throw new BusinessException("请求内容不能为空");
        }
        if (!StringUtils.hasText(order.getSkuCode())) {
            throw new BusinessException("SKU 编码不能为空");
        }
        if (order.getQuantity() == null || order.getQuantity() <= 0) {
            throw new BusinessException("数量必须大于 0");
        }
    }

    private String normalizeOperator(String operator) {
        return StringUtils.hasText(operator) ? operator.trim() : "system";
    }

    private String generateOrderNo(String prefix) {
        return prefix + LocalDateTime.now().format(NO_FORMAT)
                + String.format("%04d", ThreadLocalRandom.current().nextInt(10000));
    }
}
