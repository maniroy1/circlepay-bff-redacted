package com.tapup.user_bff.service;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.request.BusinessKycMasterRequest;
import com.tapup.user_bff.dto.request.BusinessTypeRequest;
import com.tapup.user_bff.dto.response.BusinessTypeWithKycResponse;
import com.tapup.user_bff.model.BusinessKycMaster;
import com.tapup.user_bff.model.BusinessType;
import com.tapup.user_bff.repository.BusinessKycMasterRepository;
import com.tapup.user_bff.repository.BusinessTypeRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@Service
public class BusinessTypeService {

    private final BusinessTypeRepository businessTypeRepository;
    private final BusinessKycMasterRepository businessKycMasterRepository;

    @Autowired
    public BusinessTypeService(BusinessTypeRepository businessTypeRepository, BusinessKycMasterRepository businessKycMasterRepository) {
        this.businessTypeRepository = businessTypeRepository;
        this.businessKycMasterRepository = businessKycMasterRepository;
    }

    public BusinessType createBusinessType(BusinessTypeRequest request) throws ApplicationException {
        log.info("Creating business type with identifier: {}", request.getIdentifier());

        // Check if identifier already exists
        if (businessTypeRepository.existsByIdentifier(request.getIdentifier())) {
            throw new ApplicationException("Business type with identifier '" + request.getIdentifier() + "' already exists", HttpStatus.BAD_REQUEST);
        }

        BusinessType businessType = BusinessType.builder()
                .type(request.getType())
                .description(request.getDescription())
                .identifier(request.getIdentifier())
                .build();

        BusinessType savedBusinessType = businessTypeRepository.save(businessType);
        log.info("Successfully created business type with ID: {}", savedBusinessType.getId());

        return savedBusinessType;
    }

    public List<BusinessType> getAllBusinessTypes() {
        log.info("Fetching all business types");
        return businessTypeRepository.findAll();
    }

    public List<BusinessTypeWithKycResponse> getAllBusinessTypesWithKyc() {
        log.info("Fetching all business types with KYC masters");
        
        List<BusinessType> businessTypes = businessTypeRepository.findAll();
        
        return businessTypes.stream().map(businessType -> {
            List<BusinessKycMaster> kycMasters = businessKycMasterRepository.findByBusinessTypeId(businessType.getId());
            return BusinessTypeWithKycResponse.fromBusinessType(businessType, kycMasters);
        }).collect(Collectors.toList());
    }

    public BusinessKycMaster createBusinessKycMaster(BusinessKycMasterRequest request) throws ApplicationException {
        log.info("Creating business KYC master with identifier: {} for business type ID: {}", request.getIdentifier(), request.getBusinessTypeId());

        // Validate that business type exists
        if (!businessTypeRepository.existsById(request.getBusinessTypeId())) {
            throw new ApplicationException("Business type with ID '" + request.getBusinessTypeId() + "' does not exist", HttpStatus.BAD_REQUEST);
        }

        // Check if identifier already exists
//        if (businessKycMasterRepository.existsByIdentifier(request.getIdentifier())) {
//            throw new ApplicationException("Business KYC master with identifier '" + request.getIdentifier() + "' already exists", HttpStatus.BAD_REQUEST);
//        }

        BusinessKycMaster businessKycMaster = BusinessKycMaster.builder()
                .businessTypeId(request.getBusinessTypeId())
                .name(request.getName())
                .identifier(request.getIdentifier())
                .type(request.getType())
                .build();

        BusinessKycMaster savedBusinessKycMaster = businessKycMasterRepository.save(businessKycMaster);
        log.info("Successfully created business KYC master with ID: {}", savedBusinessKycMaster.getId());

        return savedBusinessKycMaster;
    }
}