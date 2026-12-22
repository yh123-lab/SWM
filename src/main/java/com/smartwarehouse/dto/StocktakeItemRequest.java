package com.smartwarehouse.dto;

import lombok.Data;

import javax.validation.constraints.Min;
import javax.validation.constraints.NotNull;

/**
 * 盘点录入：某条明细的实盘数量
 */
@Data
public class StocktakeItemRequest {

    @NotNull(message = "明细ID不能为空")
    private Long itemId;

    @NotNull(message = "实盘数量不能为空")
    @Min(value = 0, message = "实盘数量不能为负数")
    private Integer actualQty;
}