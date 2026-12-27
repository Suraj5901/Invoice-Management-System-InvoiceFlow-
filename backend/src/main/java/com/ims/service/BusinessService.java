package com.ims.service;

import com.ims.dto.BusinessDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.*;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.*;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.List;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class BusinessService {

    private final BusinessRepository businessRepository;
    private final UserRepository userRepository;
    private final RoleRepository roleRepository;
    private final InvoiceRepository invoiceRepository;
    private final PasswordEncoder passwordEncoder;
    private final AuditLogService auditLogService;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<BusinessDtos.BusinessResponse> list(String search, Boolean active, int page, int size) {
        Page<Business> result = businessRepository.searchBusinesses(
                search, active, PageRequest.of(page, size, Sort.by("name").ascending())
        );
        List<BusinessDtos.BusinessResponse> content = result.getContent().stream()
                .map(b -> mapper.toBusinessResponse(
                        b,
                        invoiceRepository.countByBusinessId(b.getId()),
                        userRepository.countByBusinessId(b.getId())
                ))
                .toList();
        return mapper.toPageResponse(result, content);
    }

    @Transactional(readOnly = true)
    public List<BusinessDtos.BusinessResponse> listAllSimple() {
        return businessRepository.findAllByOrderByNameAsc().stream()
                .map(b -> mapper.toBusinessResponse(b, 0, 0))
                .toList();
    }

    @Transactional(readOnly = true)
    public BusinessDtos.BusinessResponse getById(Long id) {
        Business b = findOrThrow(id);
        return mapper.toBusinessResponse(b,
                invoiceRepository.countByBusinessId(id),
                userRepository.countByBusinessId(id));
    }

    @Transactional
    public BusinessDtos.BusinessResponse create(BusinessDtos.BusinessCreateRequest req) {
        String adminUsername = req.adminUsername().trim();
        String adminEmail = req.adminEmail().trim().toLowerCase();
        if (userRepository.existsByUsernameIgnoreCase(adminUsername)) {
            throw new ConflictException("Admin username '" + adminUsername + "' is already taken");
        }
        if (userRepository.existsByEmailIgnoreCase(adminEmail)) {
            throw new ConflictException("Admin email '" + adminEmail + "' is already registered");
        }
        String gstin = normalizeUpper(req.gstin());
        if (gstin != null && businessRepository.findByGstinIgnoreCase(gstin).isPresent()) {
            throw new ConflictException("A business with GSTIN '" + gstin + "' already exists");
        }

        Business business = Business.builder()
                .name(req.name().trim())
                .legalName(blankToNull(req.legalName()))
                .gstin(gstin)
                .address(req.address().trim())
                .city(req.city().trim())
                .state(req.state().trim())
                .pincode(blankToNull(req.pincode()))
                .email(blankToNull(req.email()))
                .phone(blankToNull(req.phone()))
                .website(blankToNull(req.website()))
                .logoData(blankToNull(req.logoData()))
                .bankName(blankToNull(req.bankName()))
                .bankBranch(blankToNull(req.bankBranch()))
                .bankAccountNo(blankToNull(req.bankAccountNo()))
                .bankIfsc(normalizeUpper(req.bankIfsc()))
                .termsAndConditions(blankToNull(req.termsAndConditions()))
                .defaultGstRate(req.defaultGstRate() != null ? req.defaultGstRate() : new BigDecimal("18.00"))
                .defaultPaymentTermsDays(req.defaultPaymentTermsDays() != null ? req.defaultPaymentTermsDays() : 15)
                .defaultInvoiceTemplate(req.defaultInvoiceTemplate() != null
                        ? req.defaultInvoiceTemplate() : InvoiceTemplateType.PROFESSIONAL_BLUE)
                .invoicePrefix(req.invoicePrefix().trim().toUpperCase())
                .nextInvoiceNumber(1)
                .active(req.active() == null || req.active())
                .build();

        business = businessRepository.save(business);

        Role bizAdminRole = roleRepository.findByName(RoleName.ROLE_BUSINESS_ADMIN)
                .orElseThrow(() -> new ResourceNotFoundException("Role ROLE_BUSINESS_ADMIN not initialized"));

        User adminUser = User.builder()
                .username(adminUsername)
                .fullName(req.adminFullName().trim())
                .email(adminEmail)
                .passwordHash(passwordEncoder.encode(req.adminPassword()))
                .active(true)
                .business(business)
                .roles(Set.of(bizAdminRole))
                .build();
        userRepository.save(adminUser);

        auditLogService.record(business.getId(), "CREATE_BUSINESS", "Business", business.getId(),
                "Created business '" + business.getName() + "' with admin '" + adminUsername + "'");

        return mapper.toBusinessResponse(business, 0, 1);
    }

    @Transactional
    public BusinessDtos.BusinessResponse update(Long id, BusinessDtos.BusinessUpdateRequest req) {
        Business b = findOrThrow(id);
        String gstin = normalizeUpper(req.gstin());
        if (gstin != null && businessRepository.existsByGstinIgnoreCaseAndIdNot(gstin, id)) {
            throw new ConflictException("Another business already uses GSTIN '" + gstin + "'");
        }

        b.setName(req.name().trim());
        b.setLegalName(blankToNull(req.legalName()));
        b.setGstin(gstin);
        b.setAddress(req.address().trim());
        b.setCity(req.city().trim());
        b.setState(req.state().trim());
        b.setPincode(blankToNull(req.pincode()));
        b.setEmail(blankToNull(req.email()));
        b.setPhone(blankToNull(req.phone()));
        b.setWebsite(blankToNull(req.website()));
        if (req.logoData() != null) {
            b.setLogoData(blankToNull(req.logoData()));
        }
        b.setBankName(blankToNull(req.bankName()));
        b.setBankBranch(blankToNull(req.bankBranch()));
        b.setBankAccountNo(blankToNull(req.bankAccountNo()));
        b.setBankIfsc(normalizeUpper(req.bankIfsc()));
        b.setTermsAndConditions(blankToNull(req.termsAndConditions()));
        if (req.defaultGstRate() != null) b.setDefaultGstRate(req.defaultGstRate());
        if (req.defaultPaymentTermsDays() != null) b.setDefaultPaymentTermsDays(req.defaultPaymentTermsDays());
        if (req.defaultInvoiceTemplate() != null) b.setDefaultInvoiceTemplate(req.defaultInvoiceTemplate());
        b.setInvoicePrefix(req.invoicePrefix().trim().toUpperCase());
        if (req.active() != null) b.setActive(req.active());

        b = businessRepository.save(b);
        auditLogService.record(b.getId(), "UPDATE_BUSINESS", "Business", b.getId(),
                "Updated business '" + b.getName() + "'");

        return mapper.toBusinessResponse(b,
                invoiceRepository.countByBusinessId(id),
                userRepository.countByBusinessId(id));
    }

    @Transactional
    public BusinessDtos.BusinessResponse toggleActive(Long id, boolean active) {
        Business b = findOrThrow(id);
        b.setActive(active);
        b = businessRepository.save(b);
        auditLogService.record(b.getId(), active ? "ACTIVATE_BUSINESS" : "DEACTIVATE_BUSINESS",
                "Business", b.getId(), (active ? "Activated " : "Deactivated ") + b.getName());
        return mapper.toBusinessResponse(b,
                invoiceRepository.countByBusinessId(id),
                userRepository.countByBusinessId(id));
    }

    public Business findOrThrow(Long id) {
        return businessRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found with id: " + id));
    }

    @Transactional
    public String generateNextInvoiceNumber(Long businessId, int year) {
        Business b = businessRepository.findByIdForUpdate(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found with id: " + businessId));
        int seq = b.getNextInvoiceNumber();
        b.setNextInvoiceNumber(seq + 1);
        businessRepository.save(b);
        String prefix = (b.getInvoicePrefix() == null || b.getInvoicePrefix().isBlank())
                ? "INV" : b.getInvoicePrefix().trim().toUpperCase();
        return String.format("%s-%d-%04d", prefix, year, seq);
    }

    private String blankToNull(String s) {
        return (s == null || s.isBlank()) ? null : s.trim();
    }

    private String normalizeUpper(String s) {
        String c = blankToNull(s);
        return c == null ? null : c.toUpperCase();
    }
}
