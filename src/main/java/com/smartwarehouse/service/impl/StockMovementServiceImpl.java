package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwarehouse.entity.StockMovement;
import com.smartwarehouse.mapper.StockMovementMapper;
import com.smartwarehouse.service.StockMovementService;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 库存流水 Service 实现
 */
@Service
public class StockMovementServiceImpl extends ServiceImpl<StockMovementMapper, StockMovement>
        implements StockMovementService {

    @Override
    public StockMovement record(String skuCode, String bizType, String bizNo, int changeQty,
                                int beforeQty, int afterQty, String operator, String remark) {
        StockMovement movement = new StockMovement();
        movement.setSkuCode(skuCode);
        movement.setBizType(bizType);
        movement.setBizNo(bizNo);
        movement.setChangeQty(changeQty);
        movement.setBeforeQty(beforeQty);
        movement.setAfterQty(afterQty);
        movement.setOperator(StringUtils.hasText(operator) ? operator : "system");
        movement.setRemark(remark == null ? "" : remark);
        save(movement);
        return movement;
    }

    @Override
    public Page<StockMovement> pageMovements(int pageNum, int pageSize, String skuCode, String bizType) {
        LambdaQueryWrapper<StockMovement> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(skuCode)) {
            wrapper.like(StockMovement::getSkuCode, skuCode.trim());
        }
        if (StringUtils.hasText(bizType)) {
            wrapper.eq(StockMovement::getBizType, bizType.trim());
        }
        wrapper.orderByDesc(StockMovement::getId);
        return page(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    public List<StockMovement> listByBizNo(String bizNo) {
        return list(new LambdaQueryWrapper<StockMovement>()
                .eq(StockMovement::getBizNo, bizNo)
                .orderByAsc(StockMovement::getId));
    }
}
