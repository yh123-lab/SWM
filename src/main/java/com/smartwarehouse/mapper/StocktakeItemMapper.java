package com.smartwarehouse.mapper;

import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import com.smartwarehouse.entity.StocktakeItem;
import org.apache.ibatis.annotations.Mapper;

/**
 * 盘点明细 Mapper
 */
@Mapper
public interface StocktakeItemMapper extends BaseMapper<StocktakeItem> {
}