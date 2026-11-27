package com.corrugated.erp.modules.base.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("base_paper")
public class BasePaper {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String paperCode;
    private String paperName;
    private String paperType;
    private BigDecimal grammage;
    private Integer widthMm;
    private BigDecimal unitPriceTon;
    private Long supplierId;
    private Integer status;
}
