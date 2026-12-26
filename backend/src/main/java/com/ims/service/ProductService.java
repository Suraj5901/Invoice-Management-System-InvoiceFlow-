package com.ims.service;

import com.ims.dto.PageResponse;
import com.ims.dto.ProductDtos;
import com.ims.entity.Product;
import com.ims.exception.ConflictException;
import com.ims.exception.ResourceNotFoundException;
import com.ims.mapper.EntityMapper;
import com.ims.repository.ProductRepository;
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
    private final EntityMapper mapper;

    @Transactional(readOnly = true)
    public PageResponse<ProductDtos.ProductResponse> getProducts(
            String search, BigDecimal gstRate, Boolean active, int page, int size
    ) {
        Page<Product> result = productRepository.searchProducts(
                search,
                gstRate,
                active,
                PageRequest.of(page, size, Sort.by("name").ascending())
        );
        return mapper.toPageResponse(result, result.getContent().stream().map(mapper::toProductResponse).toList());
    }

    @Transactional(readOnly = true)
    public List<ProductDtos.ProductResponse> getActiveProducts() {
        return productRepository.findByActiveTrueOrderByNameAsc()
                .stream()
                .map(mapper::toProductResponse)
                .toList();
    }

    @Transactional(readOnly = true)
    public ProductDtos.ProductResponse getProductById(Long id) {
        return mapper.toProductResponse(findOrThrow(id));
    }

    @Transactional
    public ProductDtos.ProductResponse createProduct(ProductDtos.ProductRequest req) {
        String code = req.productCode().trim().toUpperCase();
        if (productRepository.existsByProductCodeIgnoreCase(code)) {
            throw new ConflictException("Product code '" + code + "' already exists");
        }
        Product product = Product.builder()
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
    public ProductDtos.ProductResponse updateProduct(Long id, ProductDtos.ProductRequest req) {
        Product product = findOrThrow(id);
        String code = req.productCode().trim().toUpperCase();
        if (productRepository.existsByProductCodeIgnoreCaseAndIdNot(code, id)) {
            throw new ConflictException("Product code '" + code + "' already exists");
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
    public void toggleStatus(Long id, boolean active) {
        Product product = findOrThrow(id);
        product.setActive(active);
        productRepository.save(product);
    }

    @Transactional
    public void deleteProduct(Long id) {
        Product product = findOrThrow(id);
        productRepository.delete(product);
    }

    public Product findOrThrow(Long id) {
        return productRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Product not found with id: " + id));
    }

    private String blankToNull(String value) {
        return (value == null || value.isBlank()) ? null : value.trim();
    }
}
