package com.corrugated.erp.modules.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fin_ap")
public class FinAp {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String apNo;
    private Long supplierId;
    private Long purchaseOrderId;
    private String sourceType;
    private BigDecimal amount;
    private BigDecimal paidAmount;
    private BigDecimal balance;
    private LocalDate dueDate;
    private String status;
    private String remark;
    private LocalDateTime createTime;
}
