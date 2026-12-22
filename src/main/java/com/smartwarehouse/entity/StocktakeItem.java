package com.smartwarehouse.entity;

import com.baomidou.mybatisplus.annotation.FieldFill;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableField;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.io.Serializable;
import java.time.LocalDateTime;

/**
 * 盘点明细：一个 SKU 一行，保存账面数与实盘数，差异在提交时结算。
 */
@Data
@TableName("stocktake_item")
public class StocktakeItem implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 所属盘点单号 */
    private String takeNo;

    /** SKU 编码 */
    private String skuCode;

    /** 账面库存（生成盘点单时的快照） */
    private Integer bookQty;

    /** 实盘数量 */
    private Integer actualQty;

    /** 差异 = 实盘 - 账面 */
    private Integer diffQty;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
