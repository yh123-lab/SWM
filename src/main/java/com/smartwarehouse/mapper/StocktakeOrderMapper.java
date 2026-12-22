package com.smartwarehouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartwarehouse.entity.StocktakeOrder;
import org.apache.ibatis.annotations.Mapper;

/**
 * 盘点单 Mapper
 */
@Mapper
public interface StocktakeOrderMapper extends BaseMapper<StocktakeOrder> {
}