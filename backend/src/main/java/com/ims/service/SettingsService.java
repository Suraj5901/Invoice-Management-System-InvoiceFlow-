package com.ims.service;

import com.ims.dto.SettingsDtos;
import com.ims.entity.BusinessSettings;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.BusinessSettingsRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
@RequiredArgsConstructor
public class SettingsService {

    public static final Long DEFAULT_SETTINGS_ID = 1L;

    private final BusinessSettingsRepository settingsRepository;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public SettingsDtos.BusinessSettingsResponse getSettings() {
        return mapper.toSettingsResponse(getEntity());
    }

    @Transactional
    public SettingsDtos.BusinessSettingsResponse updateSettings(SettingsDtos.BusinessSettingsRequest req) {
        BusinessSettings settings = getEntity();
        settings.setCompanyName(req.companyName().trim());
        settings.setAddress(req.address().trim());
        settings.setCity(req.city().trim());
        settings.setState(req.state().trim());
        settings.setPincode(blankToNull(req.pincode()));
        settings.setPhone(blankToNull(req.phone()));
        settings.setEmail(blankToNull(req.email()));
        settings.setWebsite(blankToNull(req.website()));
        settings.setGstin(req.gstin() == null || req.gstin().isBlank() ? null : req.gstin().trim().toUpperCase());
        settings.setInvoicePrefix(req.invoicePrefix().trim().toUpperCase());
        settings.setDefaultPaymentTermsDays(req.defaultPaymentTermsDays());
        settings.setBankName(blankToNull(req.bankName()));
        settings.setBankAccountNo(blankToNull(req.bankAccountNo()));
        settings.setBankIfsc(req.bankIfsc() == null || req.bankIfsc().isBlank() ? null : req.bankIfsc().trim().toUpperCase());
        settings.setTermsAndConditions(blankToNull(req.termsAndConditions()));
        return mapper.toSettingsResponse(settingsRepository.save(settings));
    }

    public BusinessSettings getEntity() {
        return settingsRepository.findById(DEFAULT_SETTINGS_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Business settings not initialized"));
    }

    /**
     * Generates the next unique sequential invoice number atomically using a pessimistic write lock.
     */
    @Transactional
    public String generateNextInvoiceNumber(int year) {
        BusinessSettings settings = settingsRepository.findByIdForUpdate(DEFAULT_SETTINGS_ID)
                .orElseThrow(() -> new ResourceNotFoundException("Business settings not initialized"));
        int seq = settings.getNextInvoiceNumber();
        settings.setNextInvoiceNumber(seq + 1);
        settingsRepository.save(settings);
        String prefix = (settings.getInvoicePrefix() == null || settings.getInvoicePrefix().isBlank())
                ? "IMS"
                : settings.getInvoicePrefix().trim().toUpperCase();
        return String.format("%s-%d-%04d", prefix, year, seq);
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
