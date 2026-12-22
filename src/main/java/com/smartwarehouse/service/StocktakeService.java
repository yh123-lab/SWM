package com.smartwarehouse.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwarehouse.entity.StocktakeOrder;
import com.smartwarehouse.vo.StocktakeDetail;

/**
 * 盘点 Service
 */
public interface StocktakeService extends IService<StocktakeOrder> {

    /**
     * 新建盘点单：按当前库存生成账面快照
     */
    StocktakeOrder create(String operator, Long warehouseId, String remark);

    /**
     * 盘点单详情
     */
    StocktakeDetail detail(String takeNo);

    /**
     * 录入某条明细的实盘数量
     */
    void saveItem(String takeNo, Long itemId, int actualQty);

    /**
     * 提交盘点：按差异调整库存并写流水
     */
    StocktakeDetail submit(String takeNo, String operator);

    /**
     * 分页查询盘点单
     */
    Page<StocktakeOrder> pageOrders(int pageNum, int pageSize, String status);
}