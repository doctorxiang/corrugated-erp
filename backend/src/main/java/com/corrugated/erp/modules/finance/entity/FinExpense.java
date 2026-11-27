package com.corrugated.erp.modules.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fin_expense")
public class FinExpense {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String expenseNo;
    private String category;
    private BigDecimal amount;
    private LocalDate expenseDate;
    private String department;
    private String payMethod;
    private String remark;
    private String status;
    private LocalDateTime createTime;
}
