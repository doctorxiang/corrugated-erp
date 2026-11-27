package com.corrugated.erp.modules.base.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;

@Data
@TableName("base_product")
public class BaseProduct {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String productCode;
    private String productName;
    private String category;
    private String flute;
    private Integer ply;
    private BigDecimal faceGrammage;
    private BigDecimal coreGrammage;
    private BigDecimal linerGrammage;
    private Integer lengthMm;
    private Integer widthMm;
    private Integer heightMm;
    private Integer printColors;
    private Integer status;
}
