package com.tapup.user_bff.controller;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.response.SupplierTransactionUploadDto;
import com.tapup.user_bff.model.SupplierTransactionUpload;
import com.tapup.user_bff.service.SupplierTransactionUploadService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;
import java.util.Optional;

@RestController
@Slf4j
@RequestMapping("/supplier-transaction-upload")
public class SupplierTransactionUploadController {

    private final SupplierTransactionUploadService supplierTransactionUploadService;

    @Autowired
    private HttpSession session;

    @Autowired
    public SupplierTransactionUploadController(SupplierTransactionUploadService supplierTransactionUploadService) {
        this.supplierTransactionUploadService = supplierTransactionUploadService;
    }

    /**
     * Upload supplier transaction file
     * @param type the type of upload (Transaction_Data or Item_Data)
     * @param file the file to upload
     * @return ResponseEntity with the created upload record
     */
    @PostMapping("/upload")
    public ResponseEntity uploadFile(
            @RequestParam("type") String type,
            @RequestParam("file") MultipartFile file) {
        try {
            Long uploadUserId = (Long) session.getAttribute("id");
            log.info("SupplierTransactionUpload controller uploadFile request - type: {}, filename: {}, size: {} bytes, uploadUserId: {}",
                    type, file.getOriginalFilename(), file.getSize(), uploadUserId);

            // Validate user session
            if (uploadUserId == null) {
                throw new ApplicationException("User not authenticated", HttpStatus.UNAUTHORIZED);
            }

            // Validate file
            if (file.isEmpty()) {
                throw new ApplicationException("File is empty", HttpStatus.BAD_REQUEST);
            }

            // Validate file size (max 50MB)
            long maxSize = 50 * 1024 * 1024; // 50MB
            if (file.getSize() > maxSize) {
                throw new ApplicationException("File size exceeds maximum allowed size of 50MB", HttpStatus.BAD_REQUEST);
            }

            // Upload file
            SupplierTransactionUpload upload = supplierTransactionUploadService.uploadFile(uploadUserId, file, type);

            log.info("Successfully uploaded supplier transaction file with ID: {}", upload.getId());
            return ResponseEntity.ok(BaseResponse.builder()
                    .data(upload)
                    .build());

        } catch (ApplicationException e) {
            log.error("ApplicationException while uploading supplier transaction file: {}", e.getMessage());
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error uploading supplier transaction file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder()
                            .build());
        }
    }

    /**
     * Get uploads by supplier ID
     * @param lenderId the lender ID
     * @param page page number (optional, default 0)
     * @param size page size (optional, default 10)
     * @return ResponseEntity with list of uploads
     */
    @GetMapping("/supplier/{lenderId}")
    public ResponseEntity getUploadsBySupplierId(
            @PathVariable Long lenderId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            log.info("Getting supplier transaction uploads for lenderId ID: {}, page: {}, size: {}", lenderId, page, size);

            Pageable pageable = PageRequest.of(page, size);
            Page<SupplierTransactionUploadDto> uploads = supplierTransactionUploadService.getUploadsByLenderIdPaginated(lenderId, pageable);

            return ResponseEntity.ok(BaseResponse.builder()
                    .data(uploads)
                    .build());

        } catch (Exception e) {
            log.error("Error getting supplier transaction uploads for supplier ID: {}", lenderId, e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder()
                            .build());
        }
    }

    /**
     * Get uploads by upload user ID
     * @param page page number (optional, default 0)
     * @param size page size (optional, default 10)
     * @return ResponseEntity with list of uploads
     */
    @GetMapping("/my-uploads")
    public ResponseEntity getMyUploads(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "10") int size) {
        try {
            Long uploadUserId = (Long) session.getAttribute("id");
            log.info("Getting supplier transaction uploads for upload user ID: {}, page: {}, size: {}", uploadUserId, page, size);

            // Validate user session
            if (uploadUserId == null) {
                throw new ApplicationException("User not authenticated", HttpStatus.UNAUTHORIZED);
            }

            Pageable pageable = PageRequest.of(page, size);
            Page<SupplierTransactionUploadDto> uploads = supplierTransactionUploadService.getUploadsByUploadUserIdPaginated(uploadUserId, pageable);

            return ResponseEntity.ok(BaseResponse.builder()
                    .data(uploads)
                    .build());

        } catch (ApplicationException e) {
            log.error("ApplicationException while getting user uploads: {}", e.getMessage());
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error getting user uploads", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder()
                            .build());
        }
    }
}