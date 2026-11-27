package com.corrugated.erp.modules.base.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("pricing_rule")
public class PricingRule {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String flute;
    private Integer ply;
    private BigDecimal fluteCoefficient;
    private BigDecimal wasteRate;
    private BigDecimal processingFeeM2;
    private BigDecimal printFeePerColor;
    private String remark;
}
