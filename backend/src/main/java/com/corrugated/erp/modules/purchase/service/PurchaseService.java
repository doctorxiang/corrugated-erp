package com.corrugated.erp.modules.purchase.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.modules.purchase.entity.PurchaseOrder;
import com.corrugated.erp.modules.purchase.mapper.PurchaseOrderMapper;
import com.corrugated.erp.modules.finance.service.FinanceService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class PurchaseService {
    @Autowired private PurchaseOrderMapper mapper;
    @Autowired private FinanceService financeService;

    public IPage<PurchaseOrder> page(Page<PurchaseOrder> page) {
        return mapper.selectPage(page, Wrappers.<PurchaseOrder>lambdaQuery().orderByDesc(PurchaseOrder::getId));
    }

    public PurchaseOrder save(PurchaseOrder o) {
        if (o.getOrderNo() == null || o.getOrderNo().isBlank()) o.setOrderNo("PO" + System.currentTimeMillis());
        if (o.getOrderDate() == null) o.setOrderDate(LocalDate.now());
        if (o.getAmount() == null && o.getQuantityTon() != null && o.getUnitPriceTon() != null) {
            o.setAmount(o.getQuantityTon().multiply(o.getUnitPriceTon()));
        }
        if (o.getStatus() == null) o.setStatus("pending");
        mapper.insert(o);
        return o;
    }

    public void updateStatus(Long id, String status) {
        PurchaseOrder o = mapper.selectById(id);
        if (o != null) {
            o.setStatus(status);
            mapper.updateById(o);
            // 采购入库完成 → 自动生成应付账款
            if ("done".equals(status)) {
                financeService.createPayableFromPurchase(o);
            }
        }
    }
}
