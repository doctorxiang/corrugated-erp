package com.corrugated.erp.modules.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fin_ar")
public class FinAr {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String arNo;
    private Long customerId;
    private Long saleOrderId;
    private String sourceType;
    private BigDecimal amount;
    private BigDecimal receivedAmount;
    private BigDecimal balance;
    private LocalDate dueDate;
    private String status;
    private String remark;
    private LocalDateTime createTime;
}
