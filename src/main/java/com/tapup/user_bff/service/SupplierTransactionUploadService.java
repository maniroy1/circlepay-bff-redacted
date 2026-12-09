package com.tapup.user_bff.service;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.response.SupplierTransactionUploadDto;
import com.tapup.user_bff.model.SupplierTransactionUpload;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.repository.SupplierTransactionUploadRepository;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.web.multipart.MultipartFile;

import java.io.ByteArrayInputStream;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SupplierTransactionUploadService {

    private final SupplierTransactionUploadRepository supplierTransactionUploadRepository;
    private final S3Service s3Service;
    private final UserService userService;
    private final EmailService emailService;

    @Autowired
    public SupplierTransactionUploadService(SupplierTransactionUploadRepository supplierTransactionUploadRepository,
                                           S3Service s3Service,
                                           UserService userService,
                                           EmailService emailService) {
        this.supplierTransactionUploadRepository = supplierTransactionUploadRepository;
        this.s3Service = s3Service;
        this.userService = userService;
        this.emailService = emailService;
    }

    /**
     * Upload supplier transaction file
     * @param uploadUserId the user ID who is uploading the file
     * @param file the file to upload
     * @param type the type of upload (Transaction_Data or Item_Data)
     * @return the created SupplierTransactionUpload entity
     */
    public SupplierTransactionUpload uploadFile(Long uploadUserId, MultipartFile file, String type) throws ApplicationException {
        log.info("Uploading supplier transaction file for upload user ID: {}, type: {}", uploadUserId, type);

        try {
            // Validate type
            if (type == null || type.trim().isEmpty()) {
                throw new ApplicationException("Type is required and cannot be empty", HttpStatus.BAD_REQUEST);
            }

            if (!type.equals("Transaction_Data") && !type.equals("Item_Data")) {
                throw new ApplicationException("Type must be either 'Transaction_Data' or 'Item_Data'", HttpStatus.BAD_REQUEST);
            }

            // Validate file
            if (file == null || file.isEmpty()) {
                throw new ApplicationException("File is required and cannot be empty", HttpStatus.BAD_REQUEST);
            }

            // Determine lenderId based on user hierarchy
            Long lenderId = uploadUserId;

            // Fetch user from uploadUserId
            User user = userService.findById(uploadUserId);

            if (user != null && user.getOwnerId() != null) {
                // Fetch owner user from ownerId
                User ownerUser = userService.findById(user.getOwnerId());

                if (ownerUser != null) {
                    // If owner user exists, set lenderId as owner user id
                    lenderId = ownerUser.getId();
                }
                // Else lenderId remains as uploadUserId
            }
            // Else lenderId remains as uploadUserId

            // Upload file to S3
            String fileUrl = s3Service.uploadSupplierTransactionFile(
                    lenderId,
                    file.getOriginalFilename(),
                    file.getBytes(),
                    file.getContentType()
            );

            log.info("Setting lenderId as {} for uploadUserId {}", lenderId, uploadUserId);

            // Create entity
            SupplierTransactionUpload upload = SupplierTransactionUpload.builder()
                    .fileUrl(fileUrl)
                    .uploadUserId(uploadUserId)
                    .lenderId(lenderId)
                    .type(type)
                    .build();

            // Save to database
            SupplierTransactionUpload savedUpload = supplierTransactionUploadRepository.save(upload);
            log.info("Successfully saved supplier transaction upload with ID: {}", savedUpload.getId());

            // Send email notification with file attachment
            try {
                log.info("Attempting to send email notification for supplier transaction upload ID: {}", savedUpload.getId());

                // Fetch lender details
                User lenderUser = userService.findById(lenderId);
                String lenderName = "";
                String lenderBusinessName = "";
                String ownerLenderName = "";
                String ownerLenderBusinessName = "";

                if (lenderUser != null) {
                    lenderName = (lenderUser.getFirstName() != null ? lenderUser.getFirstName() : "") +
                                 " " + (lenderUser.getLastName() != null ? lenderUser.getLastName() : "");
                    lenderName = lenderName.trim();
                    lenderBusinessName = lenderUser.getBusinessName() != null ? lenderUser.getBusinessName() : "";

                    // Check if lender has owner
                    if (lenderUser.getOwnerId() != null) {
                        User ownerUser = userService.findById(lenderUser.getOwnerId());
                        if (ownerUser != null) {
                            ownerLenderName = (ownerUser.getFirstName() != null ? ownerUser.getFirstName() : "") +
                                            " " + (ownerUser.getLastName() != null ? ownerUser.getLastName() : "");
                            ownerLenderName = ownerLenderName.trim();
                            ownerLenderBusinessName = ownerUser.getBusinessName() != null ? ownerUser.getBusinessName() : "";
                        }
                    }
                }

                // Determine email body based on type
                String reportType;
                if ("Transaction_Data".equalsIgnoreCase(type)) {
                    reportType = "Sales register has been uploaded.";
                } else if ("Item_Data".equalsIgnoreCase(type)) {
                    reportType = "CCFOT report has been uploaded.";
                } else {
                    reportType = "File has been uploaded.";
                }

                // Build email body with all details
                StringBuilder emailBodyBuilder = new StringBuilder();
                emailBodyBuilder.append(reportType).append("\n\n");
                emailBodyBuilder.append("Upload Details:\n");
                emailBodyBuilder.append("- Upload ID: ").append(savedUpload.getId()).append("\n");
                emailBodyBuilder.append("- Upload User ID: ").append(uploadUserId).append("\n");
                emailBodyBuilder.append("- Lender ID: ").append(lenderId).append("\n");
                emailBodyBuilder.append("- Lender Name: ").append(lenderName).append("\n");
                emailBodyBuilder.append("- Lender Business Name: ").append(lenderBusinessName).append("\n");

                if (!ownerLenderName.isEmpty() || !ownerLenderBusinessName.isEmpty()) {
                    emailBodyBuilder.append("- Owner Lender Name: ").append(ownerLenderName).append("\n");
                    emailBodyBuilder.append("- Owner Lender Business Name: ").append(ownerLenderBusinessName).append("\n");
                }

                emailBodyBuilder.append("- File Type: ").append(type).append("\n");
                emailBodyBuilder.append("- Original Filename: ").append(file.getOriginalFilename()).append("\n");
                emailBodyBuilder.append("- File URL: ").append(fileUrl);

                String emailBody = emailBodyBuilder.toString();

                // Convert file bytes to ByteArrayInputStream
                ByteArrayInputStream attachmentStream = new ByteArrayInputStream(file.getBytes());

                // Send email with attachment to ops@example.com with CC to admin@example.com
                emailService.sendEmailWithAttachment(
                    "ops@example.com",
                    "admin@example.com",
                    "Distributor transaction upload",
                    emailBody,
                    attachmentStream,
                    file.getOriginalFilename(),
                    file.getContentType()
                );

                log.info("Successfully sent email notification for supplier transaction upload ID: {} to ops@example.com with CC to admin@example.com",
                        savedUpload.getId());

            } catch (Exception emailEx) {
                // Log error but don't fail the upload
                log.error("Failed to send email notification for supplier transaction upload ID: {}. Upload was successful but email failed. Error: {}",
                        savedUpload.getId(), emailEx.getMessage(), emailEx);
            }

            return savedUpload;
        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading supplier transaction file", e);
            throw new ApplicationException("Failed to upload supplier transaction file: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Convert entity to DTO with public URL
     */
    private SupplierTransactionUploadDto convertToDto(SupplierTransactionUpload upload) {
        String publicUrl = s3Service.getSupplierTransactionFileUrl(upload.getFileUrl());

        return SupplierTransactionUploadDto.builder()
                .id(upload.getId())
                .fileUrl(upload.getFileUrl())
                .publicUrl(publicUrl)
                .uploadUserId(upload.getUploadUserId())
                .lenderId(upload.getLenderId())
                .type(upload.getType())
                .createdAt(upload.getCreatedAt())
                .updatedAt(upload.getUpdatedAt())
                .build();
    }

    /**
     * Get upload by ID
     * @param id the upload ID
     * @return Optional containing the upload DTO if found
     */
    public Optional<SupplierTransactionUploadDto> getUploadById(Long id) {
        log.info("Getting supplier transaction upload by ID: {}", id);
        return supplierTransactionUploadRepository.findById(id)
                .map(this::convertToDto);
    }

    /**
     * Get uploads by lender ID with pagination
     * @param lenderId the lender ID
     * @param pageable pagination parameters
     * @return Page of upload DTOs for the lender
     */
    public Page<SupplierTransactionUploadDto> getUploadsByLenderIdPaginated(Long lenderId, Pageable pageable) {
        log.info("Getting paginated supplier transaction uploads for lender ID: {}", lenderId);
        Page<SupplierTransactionUpload> uploads = supplierTransactionUploadRepository.findByLenderIdOrderByCreatedAtDesc(lenderId, pageable);

        List<SupplierTransactionUploadDto> dtos = uploads.getContent().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, uploads.getTotalElements());
    }

    /**
     * Get uploads by upload user ID with pagination
     * @param uploadUserId the upload user ID
     * @param pageable pagination parameters
     * @return Page of upload DTOs by the user
     */
    public Page<SupplierTransactionUploadDto> getUploadsByUploadUserIdPaginated(Long uploadUserId, Pageable pageable) {
        log.info("Getting paginated supplier transaction uploads for upload user ID: {}", uploadUserId);
        Page<SupplierTransactionUpload> uploads = supplierTransactionUploadRepository.findByUploadUserIdOrderByCreatedAtDesc(uploadUserId, pageable);

        List<SupplierTransactionUploadDto> dtos = uploads.getContent().stream()
                .map(this::convertToDto)
                .collect(Collectors.toList());

        return new PageImpl<>(dtos, pageable, uploads.getTotalElements());
    }
}