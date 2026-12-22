package com.smartwarehouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartwarehouse.entity.StockMovement;
import org.apache.ibatis.annotations.Mapper;

/**
 * 库存流水 Mapper
 */
@Mapper
public interface StockMovementMapper extends BaseMapper<StockMovement> {
}