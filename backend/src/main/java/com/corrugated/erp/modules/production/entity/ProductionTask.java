package com.corrugated.erp.modules.production.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("production_task")
public class ProductionTask {
    @TableId(type = IdType.AUTO)
    private Long id;
    private Long planId;
    private Integer seq;
    private Long saleOrderItemId;
    private Long productId;
    private String flute;
    private BigDecimal quantity;
    private BigDecimal estimateWasteM;
    private Integer changeover;
    private String status;
}
