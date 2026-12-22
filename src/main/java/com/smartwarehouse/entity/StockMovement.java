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
 * 库存流水：每一次引起库存数量变化的动作都留一条记录，用于追溯与对账。
 *
 * <p>业务类型：IN 入库、OUT 出库、CHECK_GAIN 盘盈、CHECK_LOSS 盘亏。</p>
 */
@Data
@TableName("stock_movement")
public class StockMovement implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** SKU 编码 */
    private String skuCode;

    /** 业务类型 IN / OUT / CHECK_GAIN / CHECK_LOSS */
    private String bizType;

    /** 关联单号：出入库单号或盘点单号 */
    private String bizNo;

    /** 变化量，入库为正、出库为负 */
    private Integer changeQty;

    /** 变化前库存 */
    private Integer beforeQty;

    /** 变化后库存 */
    private Integer afterQty;

    /** 操作人 */
    private String operator;

    /** 备注 */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;
}
