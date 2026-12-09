package com.tapup.user_bff.dto.response;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.Date;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class SupplierTransactionUploadDto {

    private Long id;
    private String fileUrl;  // S3 path
    private String publicUrl;  // Pre-signed URL
    private Long uploadUserId;
    private Long lenderId;
    private String type;
    private Date createdAt;
    private Date updatedAt;
}