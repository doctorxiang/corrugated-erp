package com.corrugated.erp.modules.stock.entity;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Data
@TableName("paper_roll")
public class PaperRoll {
    @TableId(type = IdType.AUTO)
    private Long id;
    private String rollNo;
    private Long paperId;
    private Long supplierId;
    private String batchNo;
    private Integer widthMm;
    private BigDecimal fullLengthM;
    private BigDecimal remainLengthM;
    private BigDecimal weightKg;
    private Integer isRemnant;
    private String location;
    private String status;
    private LocalDateTime inTime;

    /** 计算剩余比例 */
    public BigDecimal getRemainRatio() {
        if (fullLengthM == null || fullLengthM.compareTo(BigDecimal.ZERO) == 0) return BigDecimal.ZERO;
        return remainLengthM.divide(fullLengthM, 4, java.math.RoundingMode.HALF_UP);
    }
}
