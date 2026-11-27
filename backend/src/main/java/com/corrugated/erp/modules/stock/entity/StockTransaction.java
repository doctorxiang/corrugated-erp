package com.corrugated.erp.modules.stock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("stock_transaction")
public class StockTransaction {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String bizType;
    private String bizNo;
    private Long paperId;
    private Long rollId;
    private BigDecimal quantity;
    private String unit;
    private BigDecimal afterQty;
    private String remark;
    private LocalDateTime createTime;
}
