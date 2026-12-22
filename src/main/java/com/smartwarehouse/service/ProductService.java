package com.smartwarehouse.service;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import com.smartwarehouse.entity.Product;

import java.util.List;

/**
 * 商品 Service
 */
public interface ProductService extends IService<Product> {

    /**
     * 分页查询商品
     */
    Page<Product> pageProducts(int pageNum, int pageSize, String keyword);

    /**
     * 新增商品：校验 SKU 唯一，并同步建立库存记录
     */
    Product create(Product product);

    /**
     * 修改商品
     */
    boolean update(Product product);

    /**
     * 全部上架商品
     */
    List<Product> listAll();
}