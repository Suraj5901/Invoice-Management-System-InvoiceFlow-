package com.ims.service;

import com.ims.dto.CustomerDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.Business;
import com.ims.entity.Customer;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.BusinessRepository;
import com.ims.repository.CustomerRepository;
import com.ims.repository.InvoiceRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final BusinessRepository businessRepository;
    private final InvoiceRepository invoiceRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<CustomerDtos.CustomerResponse> getCustomers(
            Long requestedBusinessId, String search, String state, Boolean active, int page, int size
    ) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        Page<Customer> result = customerRepository.searchCustomers(
                businessId, search, state, active,
                PageRequest.of(page, size, Sort.by("name").ascending())
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toCustomerResponse).toList());
    }

    @Transactional(readOnly = true)
    public List<CustomerDtos.CustomerResponse> getActiveCustomers(Long requestedBusinessId) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        return customerRepository.findByBusinessIdAndActiveTrueOrderByNameAsc(businessId)
                .stream()
                .map(mapper::toCustomerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerDtos.CustomerResponse getCustomerById(Long id, Long requestedBusinessId) {
        return mapper.toCustomerResponse(findScopedOrThrow(id, requestedBusinessId));
    }

    @Transactional
    public CustomerDtos.CustomerResponse createCustomer(Long requestedBusinessId, CustomerDtos.CustomerRequest req) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found with id: " + businessId));
        Customer customer = Customer.builder()
                .business(business)
                .name(req.name().trim())
                .email(blankToNull(req.email()))
                .mobile(req.mobile().trim())
                .address(req.address().trim())
                .city(req.city().trim())
                .state(req.state().trim())
                .pincode(blankToNull(req.pincode()))
                .gstin(normalizeGstin(req.gstin()))
                .active(req.active() == null || req.active())
                .build();
        return mapper.toCustomerResponse(customerRepository.save(customer));
    }

    @Transactional
    public CustomerDtos.CustomerResponse updateCustomer(Long id, Long requestedBusinessId, CustomerDtos.CustomerRequest req) {
        Customer customer = findScopedOrThrow(id, requestedBusinessId);
        customer.setName(req.name().trim());
        customer.setEmail(blankToNull(req.email()));
        customer.setMobile(req.mobile().trim());
        customer.setAddress(req.address().trim());
        customer.setCity(req.city().trim());
        customer.setState(req.state().trim());
        customer.setPincode(blankToNull(req.pincode()));
        customer.setGstin(normalizeGstin(req.gstin()));
        if (req.active() != null) {
            customer.setActive(req.active());
        }
        return mapper.toCustomerResponse(customerRepository.save(customer));
    }

    @Transactional
    public void deleteCustomer(Long id, Long requestedBusinessId) {
        Customer customer = findScopedOrThrow(id, requestedBusinessId);
        if (invoiceRepository.existsByCustomerIdAndBusinessId(id, customer.getBusiness().getId())) {
            throw new ConflictException("Cannot delete customer with existing invoices. Mark the customer inactive instead.");
        }
        customerRepository.delete(customer);
    }

    public Customer findScopedOrThrow(Long id, Long requestedBusinessId) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        return customerRepository.findByIdAndBusinessId(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Customer not found with id: " + id));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }

    private String normalizeGstin(String gstin) {
        String clean = blankToNull(gstin);
        return clean == null ? null : clean.toUpperCase();
    }
}
