package com.ims.service;

import com.ims.dto.SettingsDtos;
import com.ims.entity.Business;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.BusinessRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SettingsService {

    private final BusinessRepository businessRepository;
    private final SecurityUtils securityUtils;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public SettingsDtos.BusinessSettingsResponse getSettings(Long requestedBusinessId) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        return mapper.toSettingsResponse(getBusinessEntity(businessId));
    }

    @Transactional
    public SettingsDtos.BusinessSettingsResponse updateSettings(
            Long requestedBusinessId,
            SettingsDtos.BusinessSettingsRequest req
    ) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        Business b = getBusinessEntity(businessId);
        b.setName(req.companyName().trim());
        b.setLegalName(blankToNull(req.legalName()));
        b.setAddress(req.address().trim());
        b.setCity(req.city().trim());
        b.setState(req.state().trim());
        b.setPincode(blankToNull(req.pincode()));
        b.setPhone(blankToNull(req.phone()));
        b.setEmail(blankToNull(req.email()));
        b.setWebsite(blankToNull(req.website()));
        if (req.logoData() != null) {
            b.setLogoData(blankToNull(req.logoData()));
        }
        b.setGstin(normalizeUpper(req.gstin()));
        b.setInvoicePrefix(req.invoicePrefix().trim().toUpperCase());
        if (req.defaultGstRate() != null) {
            b.setDefaultGstRate(req.defaultGstRate());
        }
        b.setDefaultPaymentTermsDays(req.defaultPaymentTermsDays());
        if (req.defaultInvoiceTemplate() != null) {
            b.setDefaultInvoiceTemplate(req.defaultInvoiceTemplate());
        }
        b.setBankName(blankToNull(req.bankName()));
        b.setBankBranch(blankToNull(req.bankBranch()));
        b.setBankAccountNo(blankToNull(req.bankAccountNo()));
        b.setBankIfsc(normalizeUpper(req.bankIfsc()));
        b.setTermsAndConditions(blankToNull(req.termsAndConditions()));

        Business saved = businessRepository.save(b);
        auditLogService.record(saved.getId(), "UPDATE_SETTINGS", "Business", saved.getId(),
                "Updated business settings & template (" + saved.getDefaultInvoiceTemplate() + ")");
        return mapper.toSettingsResponse(saved);
    }

    public Business getBusinessEntity(Long businessId) {
        return businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found with id: " + businessId));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String normalizeUpper(String value) {
        String c = blankToNull(value);
        return c == null ? null : c.toUpperCase();
    }
}
