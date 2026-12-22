package com.smartwarehouse.service;

import com.smartwarehouse.entity.StockOrder;
import com.smartwarehouse.vo.ReplenishSuggestion;

import java.util.List;

/**
 * 补货 Service：由低库存推导建议补货量，并可一键转入库
 */
public interface ReplenishService {

    /**
     * 计算补货建议
     */
    List<ReplenishSuggestion> suggestions();

    /**
     * 按建议生成入库单
     */
    StockOrder createInbound(String skuCode, int quantity, String operator, String remark);
}