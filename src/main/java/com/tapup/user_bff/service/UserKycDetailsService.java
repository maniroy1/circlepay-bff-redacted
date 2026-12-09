package com.tapup.user_bff.service;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.request.UserKycDetailsRequest;
import com.tapup.user_bff.dto.response.UserKycDetailsResponse;
import com.tapup.user_bff.model.UserKycDetails;
import com.tapup.user_bff.repository.BusinessKycMasterRepository;
import com.tapup.user_bff.repository.BusinessTypeRepository;
import com.tapup.user_bff.repository.UserKycDetailsRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.IOException;
import java.util.List;
import java.util.Optional;
import java.util.Arrays;
import java.util.stream.Collectors;

@Slf4j
@Service
public class UserKycDetailsService {

    private final UserKycDetailsRepository userKycDetailsRepository;
    private final BusinessTypeRepository businessTypeRepository;
    private final BusinessKycMasterRepository businessKycMasterRepository;
    private final S3Service s3Service;

    @Autowired
    public UserKycDetailsService(UserKycDetailsRepository userKycDetailsRepository,
                                BusinessTypeRepository businessTypeRepository,
                                BusinessKycMasterRepository businessKycMasterRepository,
                                S3Service s3Service) {
        this.userKycDetailsRepository = userKycDetailsRepository;
        this.businessTypeRepository = businessTypeRepository;
        this.businessKycMasterRepository = businessKycMasterRepository;
        this.s3Service = s3Service;
    }

    public UserKycDetails createOrUpdateUserKycDetails(Long userId, UserKycDetailsRequest request, MultipartFile file) throws ApplicationException, IOException {
        log.info("Creating/Updating user KYC details for userId: {}, businessTypeId: {}, businessKycMasterId: {}, businessKycIdentifier: {}", 
                userId, request.getBusinessTypeId(), request.getBusinessKycMasterId(), request.getBusinessKycIdentifier());

        // Validate that business type exists
        if (!businessTypeRepository.existsById(request.getBusinessTypeId())) {
            throw new ApplicationException("Business type with ID '" + request.getBusinessTypeId() + "' does not exist", HttpStatus.BAD_REQUEST);
        }

        // Validate that business KYC master exists
        if (!businessKycMasterRepository.existsById(request.getBusinessKycMasterId())) {
            throw new ApplicationException("Business KYC master with ID '" + request.getBusinessKycMasterId() + "' does not exist", HttpStatus.BAD_REQUEST);
        }

        // Validate that the KYC master belongs to the business type
        var businessKycMaster = businessKycMasterRepository.findById(request.getBusinessKycMasterId()).get();
        if (!businessKycMaster.getBusinessTypeId().equals(request.getBusinessTypeId())) {
            throw new ApplicationException("Business KYC master does not belong to the specified business type", HttpStatus.BAD_REQUEST);
        }

        // Check if user KYC details already exist for this KYC identifier
        Optional<UserKycDetails> existingKyc = userKycDetailsRepository.findByUserIdAndBusinessKycIdentifier(userId, request.getBusinessKycIdentifier());
        
        // Check if existing KYC is already approved
        if (existingKyc.isPresent() && "APPROVED".equals(existingKyc.get().getStatus())) {
            throw new ApplicationException("KYC details are already approved and cannot be modified", HttpStatus.BAD_REQUEST);
        }
        
        UserKycDetails userKycDetails;
        String fileUrl = null;

        // Log file upload status
        log.info("Processing KYC details for userId: {}, businessKycIdentifier: {}, file received: {}", 
                userId, request.getBusinessKycIdentifier(), file != null && !file.isEmpty());

        // Handle file upload if provided
        if (file != null && !file.isEmpty()) {
            try {
                // Validate file type
                String contentType = file.getContentType();
                if (contentType == null || (!contentType.startsWith("image/") && !contentType.equals("application/pdf"))) {
                    throw new ApplicationException("File must be an image or PDF", HttpStatus.BAD_REQUEST);
                }

                // Validate file size (max 10MB)
                long maxSize = 10 * 1024 * 1024; // 10MB
                if (file.getSize() > maxSize) {
                    throw new ApplicationException("File size exceeds 10MB limit", HttpStatus.BAD_REQUEST);
                }

                // Upload to S3
                fileUrl = s3Service.uploadKycDocument(
                        userId, 
                        file.getOriginalFilename(), 
                        file.getBytes(), 
                        file.getContentType()
                );
                
                log.info("Successfully uploaded KYC document to S3: {}", fileUrl);
            } catch (IOException e) {
                log.error("Error reading file content", e);
                throw new IOException("Error reading file content", e);
            }
        }

        if (existingKyc.isPresent()) {
            // Update existing record
            userKycDetails = existingKyc.get();
            userKycDetails.setBusinessKycIdentifier(request.getBusinessKycIdentifier());
            userKycDetails.setText(request.getText());
            userKycDetails.setStatus("PENDING"); // Reset status when updated
            
            if (fileUrl != null) {
                userKycDetails.setUrl(fileUrl);
            }
            
            log.info("Updating existing user KYC details with ID: {}", userKycDetails.getId());
        } else {
            // Create new record
            userKycDetails = UserKycDetails.builder()
                    .userId(userId)
                    .businessTypeId(request.getBusinessTypeId())
                    .businessKycMasterId(request.getBusinessKycMasterId())
                    .businessKycIdentifier(request.getBusinessKycIdentifier())
                    .url(fileUrl)
                    .text(request.getText())
                    .status("PENDING")
                    .build();
            
            log.info("Creating new user KYC details");
        }

        UserKycDetails savedKycDetails = userKycDetailsRepository.save(userKycDetails);
        log.info("Successfully saved user KYC details with ID: {}", savedKycDetails.getId());

        return savedKycDetails;
    }

    public List<UserKycDetails> getUserKycDetails(Long userId) {
        log.info("Fetching KYC details for user: {}", userId);
        return userKycDetailsRepository.findByUserId(userId);
    }

    public List<UserKycDetails> getUserKycDetailsByBusinessType(Long userId, Long businessTypeId) {
        log.info("Fetching KYC details for user: {} and business type: {}", userId, businessTypeId);
        return userKycDetailsRepository.findByUserIdAndBusinessTypeId(userId, businessTypeId);
    }

    public String getKycDocumentSignedUrl(Long userId, Long kycDetailsId) throws ApplicationException {
        log.info("Generating signed URL for KYC document - userId: {}, kycDetailsId: {}", userId, kycDetailsId);
        
        Optional<UserKycDetails> kycDetails = userKycDetailsRepository.findById(kycDetailsId);
        
        if (kycDetails.isEmpty()) {
            throw new ApplicationException("KYC details not found", HttpStatus.NOT_FOUND);
        }

        UserKycDetails kyc = kycDetails.get();
        
        // Verify the KYC belongs to the user
        if (!kyc.getUserId().equals(userId)) {
            throw new ApplicationException("Access denied to this KYC document", HttpStatus.FORBIDDEN);
        }

        if (kyc.getUrl() == null || kyc.getUrl().isEmpty()) {
            throw new ApplicationException("No document uploaded for this KYC", HttpStatus.NOT_FOUND);
        }

        return s3Service.getKycDocumentUrl(kyc.getUrl());
    }

    public List<UserKycDetailsResponse> getUserKycDetailsWithSignedUrls(Long userId) {
        log.info("Fetching KYC details with signed URLs for user: {}", userId);
        
        // Get KYC details with specific statuses
        List<String> allowedStatuses = Arrays.asList("PENDING", "APPROVED", "REJECTED");
        List<UserKycDetails> kycDetailsList = userKycDetailsRepository.findByUserId(userId);
        
        return kycDetailsList.stream()
                .filter(kyc -> allowedStatuses.contains(kyc.getStatus()))
                .map(kyc -> {
                    String signedUrl = null;
                    if (kyc.getUrl() != null && !kyc.getUrl().isEmpty()) {
                        try {
                            signedUrl = s3Service.getKycDocumentUrl(kyc.getUrl());
                        } catch (Exception e) {
                            log.error("Error generating signed URL for KYC ID: {}", kyc.getId(), e);
                        }
                    }
                    
                    return UserKycDetailsResponse.builder()
                            .id(kyc.getId())
                            .businessTypeId(kyc.getBusinessTypeId())
                            .businessKycMasterId(kyc.getBusinessKycMasterId())
                            .businessKycIdentifier(kyc.getBusinessKycIdentifier())
                            .signedUrl(signedUrl)
                            .text(kyc.getText())
                            .status(kyc.getStatus())
                            .build();
                })
                .collect(Collectors.toList());
    }
}