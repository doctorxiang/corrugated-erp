package com.corrugated.erp.modules.purchase.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDate;

@Data
@TableName("purchase_order")
public class PurchaseOrder {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String orderNo;
    private Long supplierId;
    private Long paperId;
    private BigDecimal quantityTon;
    private BigDecimal unitPriceTon;
    private BigDecimal amount;
    private String status;
    private LocalDate orderDate;
}
