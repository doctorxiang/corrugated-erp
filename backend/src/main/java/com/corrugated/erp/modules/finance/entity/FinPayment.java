package com.corrugated.erp.modules.finance.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;

@Data
@TableName("fin_payment")
public class FinPayment {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String paymentNo;
    @TableField("direction")
    private String direction;
    private Long partnerId;
    private String partnerType;
    private BigDecimal amount;
    private LocalDate payDate;
    private String method;
    private String refType;
    private Long refId;
    private String remark;
    private String operator;
    private LocalDateTime createTime;
}
