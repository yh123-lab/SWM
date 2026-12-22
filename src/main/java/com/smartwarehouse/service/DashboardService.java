package com.smartwarehouse.service;

import com.smartwarehouse.vo.DashboardVO;

/**
 * 运营看板 Service
 */
public interface DashboardService {

    /**
     * 看板汇总数据
     */
    DashboardVO overview();
}