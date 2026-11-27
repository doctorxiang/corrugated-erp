package com.corrugated.erp.modules.base.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("base_partner")
public class BasePartner {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String type;
    private String name;
    private String contact;
    private String phone;
    private String address;
    private BigDecimal creditLimit;
    private Integer status;
    private LocalDateTime createTime;
}
