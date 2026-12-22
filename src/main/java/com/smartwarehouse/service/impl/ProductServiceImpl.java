package com.smartwarehouse.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.smartwarehouse.common.BusinessException;
import com.smartwarehouse.entity.Inventory;
import com.smartwarehouse.entity.Product;
import com.smartwarehouse.mapper.ProductMapper;
import com.smartwarehouse.service.InventoryService;
import com.smartwarehouse.service.ProductService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 商品 Service 实现。
 *
 * <p>重构要点：新增商品与建立库存记录放在同一事务里，避免出现"有商品无库存"的脏数据；
 * SKU 唯一性在服务层先查一次，数据库唯一索引兜底并发场景。</p>
 */
@Service
public class ProductServiceImpl extends ServiceImpl<ProductMapper, Product> implements ProductService {

    @Autowired
    private InventoryService inventoryService;

    @Override
    public Page<Product> pageProducts(int pageNum, int pageSize, String keyword) {
        LambdaQueryWrapper<Product> wrapper = new LambdaQueryWrapper<>();
        if (StringUtils.hasText(keyword)) {
            String kw = keyword.trim();
            // 关键字在括号内做 OR，避免与外层条件（如逻辑删除）组合后被 OR 打穿
            wrapper.and(w -> w.like(Product::getProductName, kw)
                    .or().like(Product::getSkuCode, kw)
                    .or().like(Product::getBarcode, kw));
        }
        wrapper.orderByDesc(Product::getId);
        return page(new Page<>(pageNum, pageSize), wrapper);
    }

    @Override
    @Transactional
    public Product create(Product product) {
        validateProduct(product);
        product.setSkuCode(product.getSkuCode().trim());
        long exists = count(new LambdaQueryWrapper<Product>()
                .eq(Product::getSkuCode, product.getSkuCode()));
        if (exists > 0) {
            throw new BusinessException("SKU 编码已存在：" + product.getSkuCode());
        }
        product.setId(null);
        if (product.getStatus() == null) {
            product.setStatus(1);
        }
        if (!save(product)) {
            throw new BusinessException(500, "商品保存失败");
        }
        // 同步建立库存记录，保证后续出入库、盘点有账可查
        Inventory inventory = new Inventory();
        inventory.setSkuCode(product.getSkuCode());
        inventory.setWarehouseId(1L);
        inventory.setShelfCode("");
        inventory.setQuantity(0);
        inventory.setLockedQuantity(0);
        inventory.setVersion(0);
        inventoryService.save(inventory);
        return product;
    }

    @Override
    @Transactional
    public boolean update(Product product) {
        if (product.getId() == null) {
            throw new BusinessException("商品ID不能为空");
        }
        validateProduct(product);
        Product existing = getById(product.getId());
        if (existing == null) {
            throw new BusinessException("商品不存在或已被删除");
        }
        if (!existing.getSkuCode().equals(product.getSkuCode())) {
            throw new BusinessException("SKU 编码不允许修改，请新建商品");
        }
        boolean ok = updateById(product);
        if (!ok) {
            throw new BusinessException(409, "商品已被其他操作修改，请刷新后重试");
        }
        return true;
    }

    @Override
    public List<Product> listAll() {
        return list(new LambdaQueryWrapper<Product>().orderByAsc(Product::getSkuCode));
    }

    private void validateProduct(Product product) {
        if (product == null) {
            throw new BusinessException("商品信息不能为空");
        }
        if (!StringUtils.hasText(product.getSkuCode())) {
            throw new BusinessException("SKU 编码不能为空");
        }
        if (!StringUtils.hasText(product.getProductName())) {
            throw new BusinessException("商品名称不能为空");
        }
        if (product.getSkuCode().trim().length() > 50) {
            throw new BusinessException("SKU 编码长度不能超过 50 个字符");
        }
        if (product.getMinStock() != null && product.getMaxStock() != null
                && product.getMaxStock() > 0 && product.getMaxStock() < product.getMinStock()) {
            throw new BusinessException("最高库存阈值不能小于最低库存阈值");
        }
    }
}
