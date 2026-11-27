package com.corrugated.erp.modules.base.service;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.corrugated.erp.modules.base.entity.*;
import com.corrugated.erp.modules.base.mapper.*;
import com.baomidou.mybatisplus.core.toolkit.Wrappers;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

import java.util.List;

/** 基础资料服务：客户/供应商/原纸/产品/计价规则 */
@Service
public class BaseDataService {
    @Autowired private BasePartnerMapper partnerMapper;
    @Autowired private BasePaperMapper paperMapper;
    @Autowired private BaseProductMapper productMapper;
    @Autowired private PricingRuleMapper ruleMapper;

    public IPage<BasePartner> pagePartners(Page<BasePartner> page, String type) {
        return partnerMapper.selectPage(page, Wrappers.<BasePartner>lambdaQuery()
                .eq(type != null && !type.isBlank(), BasePartner::getType, type)
                .orderByDesc(BasePartner::getId));
    }
    public List<BasePartner> listPartners(String type) {
        return partnerMapper.selectList(Wrappers.<BasePartner>lambdaQuery()
                .eq(type != null && !type.isBlank(), BasePartner::getType, type));
    }
    public void savePartner(BasePartner p) { partnerMapper.insert(p); }
    public void updatePartner(BasePartner p) { partnerMapper.updateById(p); }
    public void deletePartner(Long id) { partnerMapper.deleteById(id); }

    public IPage<BasePaper> pagePapers(Page<BasePaper> page) {
        return paperMapper.selectPage(page, Wrappers.<BasePaper>lambdaQuery().orderByDesc(BasePaper::getId));
    }
    public List<BasePaper> listPapers() { return paperMapper.selectList(null); }
    public void savePaper(BasePaper p) { paperMapper.insert(p); }
    public void updatePaper(BasePaper p) { paperMapper.updateById(p); }
    public void deletePaper(Long id) { paperMapper.deleteById(id); }

    public IPage<BaseProduct> pageProducts(Page<BaseProduct> page) {
        return productMapper.selectPage(page, Wrappers.<BaseProduct>lambdaQuery().orderByDesc(BaseProduct::getId));
    }
    public List<BaseProduct> listProducts() { return productMapper.selectList(null); }
    public BaseProduct getProduct(Long id) { return productMapper.selectById(id); }
    public void saveProduct(BaseProduct p) { productMapper.insert(p); }
    public void updateProduct(BaseProduct p) { productMapper.updateById(p); }
    public void deleteProduct(Long id) { productMapper.deleteById(id); }

    public List<PricingRule> listRules() { return ruleMapper.selectList(null); }
    public void saveRule(PricingRule r) { ruleMapper.insert(r); }
    public void updateRule(PricingRule r) { ruleMapper.updateById(r); }
}
