package com.ims.service;

import com.ims.dto.PageResponse;
import com.ims.dto.ProductDtos;
import com.ims.entity.Business;
import com.ims.entity.Product;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.BusinessRepository;
import com.ims.repository.ProductRepository;
import com.ims.security.SecurityUtils;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.List;

@Service
@RequiredArgsConstructor
public class ProductService {

    private final ProductRepository productRepository;
    private final BusinessRepository businessRepository;
    private final SecurityUtils securityUtils;
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<ProductDtos.ProductResponse> getProducts(
            Long requestedBusinessId, String search, BigDecimal gstRate, Boolean active, int page, int size
    ) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        Page<Product> result = productRepository.searchProducts(
                businessId, search, gstRate, active,
                PageRequest.of(page, size, Sort.by("name").ascending())
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toProductResponse).toList());
    }

    @Transactional(readOnly = true)
    public List<ProductDtos.ProductResponse> getActiveProducts(Long requestedBusinessId) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        return productRepository.findByBusinessIdAndActiveTrueOrderByNameAsc(businessId)
                .stream()
                .map(mapper::toProductResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDtos.ProductResponse getProductById(Long id, Long requestedBusinessId) {
        return mapper.toProductResponse(findScopedOrThrow(id, requestedBusinessId));
    }

    @Transactional
    public ProductDtos.ProductResponse createProduct(Long requestedBusinessId, ProductDtos.ProductRequest req) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        Business business = businessRepository.findById(businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Business not found with id: " + businessId));
        String code = req.productCode().trim().toUpperCase();
        if (productRepository.existsByBusinessIdAndProductCodeIgnoreCase(businessId, code)) {
            throw new ConflictException("Product code '" + code + "' already exists in your business");
        }
        Product product = Product.builder()
                .business(business)
                .name(req.name().trim())
                .productCode(code)
                .hsnSacCode(blankToNull(req.hsnSacCode()))
                .description(blankToNull(req.description()))
                .unitPrice(req.unitPrice().setScale(2, RoundingMode.HALF_UP))
                .gstRate(req.gstRate().setScale(2, RoundingMode.HALF_UP))
                .unit(req.unit().trim())
                .active(req.active() == null || req.active())
                .build();
        return mapper.toProductResponse(productRepository.save(product));
    }

    @Transactional
    public ProductDtos.ProductResponse updateProduct(Long id, Long requestedBusinessId, ProductDtos.ProductRequest req) {
        Product product = findScopedOrThrow(id, requestedBusinessId);
        Long businessId = product.getBusiness().getId();
        String code = req.productCode().trim().toUpperCase();
        if (productRepository.existsByBusinessIdAndProductCodeIgnoreCaseAndIdNot(businessId, code, id)) {
            throw new ConflictException("Product code '" + code + "' already exists in your business");
        }
        product.setName(req.name().trim());
        product.setProductCode(code);
        product.setHsnSacCode(blankToNull(req.hsnSacCode()));
        product.setDescription(blankToNull(req.description()));
        product.setUnitPrice(req.unitPrice().setScale(2, RoundingMode.HALF_UP));
        product.setGstRate(req.gstRate().setScale(2, RoundingMode.HALF_UP));
        product.setUnit(req.unit().trim());
        if (req.active() != null) {
            product.setActive(req.active());
        }
        return mapper.toProductResponse(productRepository.save(product));
    }

    @Transactional
    public void toggleStatus(Long id, Long requestedBusinessId, boolean active) {
        Product product = findScopedOrThrow(id, requestedBusinessId);
        product.setActive(active);
        productRepository.save(product);
    }

    @Transactional
    public void deleteProduct(Long id, Long requestedBusinessId) {
        Product product = findScopedOrThrow(id, requestedBusinessId);
        productRepository.delete(product);
    }

    public Product findScopedOrThrow(Long id, Long requestedBusinessId) {
        Long businessId = securityUtils.requireBusinessId(requestedBusinessId);
        return productRepository.findByIdAndBusinessId(id, businessId)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
