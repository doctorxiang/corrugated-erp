package com.corrugated.erp.modules.production.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("production_plan")
public class ProductionPlan {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String planNo;
    private LocalDate planDate;
    private String machine;
    private String status;
    private Integer totalChangeovers;
    private BigDecimal estimatedWasteM;
    private String algorithm;
    private LocalDateTime createTime;
}
