package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwarehouse.common.BusinessException;
import com.smartwarehouse.entity.AlertRecord;
import com.smartwarehouse.entity.Inventory;
import com.smartwarehouse.entity.Product;
import com.smartwarehouse.mapper.AlertRecordMapper;
import com.smartwarehouse.mapper.InventoryMapper;
import com.smartwarehouse.mapper.ProductMapper;
import com.smartwarehouse.service.AlertService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

/**
 * 预警 Service 实现。
 *
 * <p>重构要点：同一 SKU 在存在未处理预警时不再重复插入，避免定时任务每 30 分钟
 * 就把预警表撑爆（原实现会重复入库）。</p>
 */
@Service
public class AlertServiceImpl extends ServiceImpl<AlertRecordMapper, AlertRecord> implements AlertService {

    @Autowired
    private ProductMapper productMapper;

    @Autowired
    private InventoryMapper inventoryMapper;

    @Override
    @Scheduled(cron = "${warehouse.alert.scan-cron:0 */30 * * * ?}")
    public List<AlertRecord> scanLowStock() {
        List<AlertRecord> alerts = new ArrayList<>();
        List<Product> products = productMapper.selectList(null);
        for (Product product : products) {
            if (product.getMinStock() == null || product.getMinStock() <= 0) {
                continue;
            }
            Inventory inventory = inventoryMapper.selectOne(new LambdaQueryWrapper<Inventory>()
                    .eq(Inventory::getSkuCode, product.getSkuCode()));
            if (inventory == null) {
                continue;
            }
            int available = inventory.getQuantity()
                    - (inventory.getLockedQuantity() == null ? 0 : inventory.getLockedQuantity());
            if (available >= product.getMinStock()) {
                continue;
            }
            // 已存在未处理预警则跳过，保证"一个 SKU 至多一条待处理预警"
            long pending = count(new LambdaQueryWrapper<AlertRecord>()
                    .eq(AlertRecord::getSkuCode, product.getSkuCode())
                    .eq(AlertRecord::getAlertType, "LOW_STOCK")
                    .eq(AlertRecord::getHandled, false));
            if (pending > 0) {
                continue;
            }
            AlertRecord record = new AlertRecord();
            record.setSkuCode(product.getSkuCode());
            record.setAlertType("LOW_STOCK");
            record.setAlertLevel(calculateLevel(available, product.getMinStock()));
            record.setCurrentStock(available);
            record.setThreshold(product.getMinStock());
            record.setHandled(false);
            save(record);
            alerts.add(record);
        }
        return alerts;
    }

    @Override
    public List<AlertRecord> listUnhandled() {
        return list(new LambdaQueryWrapper<AlertRecord>()
                .eq(AlertRecord::getHandled, false)
                .orderByDesc(AlertRecord::getId));
    }

    @Override
    public void handle(Long id, String operator) {
        AlertRecord record = getById(id);
        if (record == null) {
            throw new BusinessException("预警记录不存在");
        }
        if (Boolean.TRUE.equals(record.getHandled())) {
            throw new BusinessException("该预警已处理，请勿重复提交");
        }
        record.setHandled(true);
        record.setHandledBy(StringUtils.hasText(operator) ? operator : "system");
        record.setHandledTime(LocalDateTime.now());
        if (!updateById(record)) {
            throw new BusinessException(409, "预警状态已被其他操作修改，请刷新后重试");
        }
    }

    private String calculateLevel(int current, int min) {
        double ratio = min <= 0 ? 0 : (double) current / min;
        if (ratio <= 0.3) {
            return "CRITICAL";
        }
        if (ratio <= 0.6) {
            return "WARNING";
        }
        return "NOTICE";
    }
}
