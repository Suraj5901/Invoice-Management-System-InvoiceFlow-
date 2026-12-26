package com.ims.service;

import com.ims.dto.CustomerDtos;
import com.ims.dto.PageResponse;
import com.ims.entity.Customer;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.CustomerRepository;
import com.ims.repository.InvoiceRepository;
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
    private final InvoiceRepository invoiceRepository;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<CustomerDtos.CustomerResponse> getCustomers(
            String search, String state, Boolean active, int page, int size
    ) {
        Page<Customer> result = customerRepository.searchCustomers(
                search,
                state,
                active,
                PageRequest.of(page, size, Sort.by("name").ascending())
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toCustomerResponse).toList());
    }

    @Transactional(readOnly = true)
    public List<CustomerDtos.CustomerResponse> getActiveCustomers() {
        return customerRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(mapper::toCustomerResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public CustomerDtos.CustomerResponse getCustomerById(Long id) {
        return mapper.toCustomerResponse(findOrThrow(id));
    }

    @Transactional
    public CustomerDtos.CustomerResponse createCustomer(CustomerDtos.CustomerRequest req) {
        Customer customer = Customer.builder()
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
    public CustomerDtos.CustomerResponse updateCustomer(Long id, CustomerDtos.CustomerRequest req) {
        Customer customer = findOrThrow(id);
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
    public void deleteCustomer(Long id) {
        Customer customer = findOrThrow(id);
        if (invoiceRepository.existsByCustomerId(id)) {
            throw new ConflictException("Cannot delete customer with existing invoices. Mark the customer inactive instead.");
        }
        customerRepository.delete(customer);
    }

    public Customer findOrThrow(Long id) {
        return customerRepository.findById(id)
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
