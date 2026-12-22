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
 * 盘点单。
 *
 * <p>状态流转：DRAFT（草稿，可录入实盘数）→ SUBMITTED（已提交，差异已调整库存，不可再改）。</p>
 */
@Data
@TableName("stocktake_order")
public class StocktakeOrder implements Serializable {

    private static final long serialVersionUID = 1L;

    @TableId(type = IdType.AUTO)
    private Long id;

    /** 盘点单号（唯一） */
    private String takeNo;

    /** 仓库编号，0 表示全部仓库 */
    private Long warehouseId;

    /** 状态 DRAFT / SUBMITTED */
    private String status;

    /** 盘点人 */
    private String operator;

    /** 备注 */
    private String remark;

    @TableField(fill = FieldFill.INSERT)
    private LocalDateTime createTime;

    /** 提交（调整库存）时间 */
    private LocalDateTime submitTime;
}
