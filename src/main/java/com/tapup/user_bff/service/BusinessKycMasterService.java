package com.tapup.user_bff.service;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.request.BusinessKycMasterRequest;
import com.tapup.user_bff.model.BusinessKycMaster;
import com.tapup.user_bff.repository.BusinessKycMasterRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.util.List;

@Slf4j
@Service
public class BusinessKycMasterService {

    private final BusinessKycMasterRepository businessKycMasterRepository;

    @Autowired
    public BusinessKycMasterService(BusinessKycMasterRepository businessKycMasterRepository) {
        this.businessKycMasterRepository = businessKycMasterRepository;
    }

    public BusinessKycMaster createBusinessKycMaster(BusinessKycMasterRequest request) throws ApplicationException {
        log.info("Creating business KYC master with identifier: {}", request.getIdentifier());

        // Check if identifier already exists
        if (businessKycMasterRepository.existsByIdentifier(request.getIdentifier())) {
            throw new ApplicationException("Business KYC master with identifier '" + request.getIdentifier() + "' already exists", HttpStatus.BAD_REQUEST);
        }

        BusinessKycMaster businessKycMaster = BusinessKycMaster.builder()
                .businessTypeId(request.getBusinessTypeId())
                .name(request.getName())
                .identifier(request.getIdentifier())
                .type(request.getType())
                .category(request.getCategory())
                .build();

        BusinessKycMaster savedBusinessKycMaster = businessKycMasterRepository.save(businessKycMaster);
        log.info("Successfully created business KYC master with ID: {}", savedBusinessKycMaster.getId());

        return savedBusinessKycMaster;
    }

    public List<BusinessKycMaster> getAllBusinessKycMasters() {
        log.info("Fetching all business KYC masters");
        return businessKycMasterRepository.findAll();
    }

    public List<BusinessKycMaster> getBusinessKycMastersByBusinessTypeId(Long businessTypeId) {
        log.info("Fetching business KYC masters for business type ID: {}", businessTypeId);
        return businessKycMasterRepository.findByBusinessTypeId(businessTypeId);
    }

    public List<BusinessKycMaster> getBusinessKycMastersByType(String type) {
        log.info("Fetching business KYC masters for type: {}", type);
        return businessKycMasterRepository.findByType(type);
    }
}