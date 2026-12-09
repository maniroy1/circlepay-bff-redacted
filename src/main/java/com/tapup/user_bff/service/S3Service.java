package com.tapup.user_bff.service;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.stereotype.Service;
import software.amazon.awssdk.core.sync.RequestBody;
import software.amazon.awssdk.services.s3.S3Client;
import software.amazon.awssdk.services.s3.model.*;
import software.amazon.awssdk.services.s3.presigner.S3Presigner;
import software.amazon.awssdk.services.s3.presigner.model.GetObjectPresignRequest;
import software.amazon.awssdk.services.s3.presigner.model.PresignedGetObjectRequest;

import java.time.Duration;
import java.time.Instant;
import java.util.UUID;

@Slf4j
@Service
public class S3Service {

    private final S3Client s3Client;
    private final S3Presigner s3Presigner;
    private final String bucketName;
    private final String invoiceBucketName;
    private final String kycBucketName;
    private final String supplierTransactionUploadBucketName;
    private final String collectionLedgerBucketName;

    public S3Service(S3Client s3Client,
                     S3Presigner s3Presigner,
                     @Value("${aws.s3.bill-bucket}") String bucketName,
                     @Value("${aws.s3.invoice-bucket:your-invoice-bucket}") String invoiceBucketName,
                     @Value("${aws.s3.kyc-bucket:your-kyc-bucket}") String kycBucketName,
                     @Value("${aws.s3.supplier-transaction-upload-bucket:your-supplier-upload-bucket}") String supplierTransactionUploadBucketName,
                     @Value("${aws.s3.collection-ledger-bucket:your-collection-ledger-bucket}") String collectionLedgerBucketName) {
        this.s3Client = s3Client;
        this.s3Presigner = s3Presigner;
        this.bucketName = bucketName;
        this.invoiceBucketName = invoiceBucketName;
        this.kycBucketName = kycBucketName;
        this.supplierTransactionUploadBucketName = supplierTransactionUploadBucketName;
        this.collectionLedgerBucketName = collectionLedgerBucketName;
        createBucketIfNotExists();
        createInvoiceBucketIfNotExists();
        createKycBucketIfNotExists();
        createSupplierTransactionUploadBucketIfNotExists();
        createCollectionLedgerBucketIfNotExists();
    }

    private void createBucketIfNotExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder()
                    .bucket(bucketName)
                    .build());
            log.info("Bucket {} already exists", bucketName);
        } catch (NoSuchBucketException e) {
            try {
                s3Client.createBucket(CreateBucketRequest.builder()
                        .bucket(bucketName)
                        .build());
                log.info("Created bucket {}", bucketName);
            } catch (Exception ex) {
                log.error("Error creating bucket {}", bucketName, ex);
                throw new RuntimeException("Failed to create S3 bucket", ex);
            }
        } catch (Exception e) {
            log.error("Error checking bucket existence", e);
            throw new RuntimeException("Failed to check S3 bucket existence", e);
        }
    }

    private void createInvoiceBucketIfNotExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder()
                    .bucket(invoiceBucketName)
                    .build());
            log.info("Invoice bucket {} already exists", invoiceBucketName);
        } catch (NoSuchBucketException e) {
            try {
                s3Client.createBucket(CreateBucketRequest.builder()
                        .bucket(invoiceBucketName)
                        .build());
                log.info("Created invoice bucket {}", invoiceBucketName);
            } catch (Exception ex) {
                log.error("Error creating invoice bucket {}", invoiceBucketName, ex);
                throw new RuntimeException("Failed to create S3 invoice bucket", ex);
            }
        } catch (Exception e) {
            log.error("Error checking invoice bucket existence", e);
            throw new RuntimeException("Failed to check S3 invoice bucket existence", e);
        }
    }

    private void createKycBucketIfNotExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder()
                    .bucket(kycBucketName)
                    .build());
            log.info("KYC bucket {} already exists", kycBucketName);
        } catch (NoSuchBucketException e) {
            try {
                s3Client.createBucket(CreateBucketRequest.builder()
                        .bucket(kycBucketName)
                        .build());
                log.info("Created KYC bucket {}", kycBucketName);
            } catch (Exception ex) {
                log.error("Error creating KYC bucket {}", kycBucketName, ex);
                throw new RuntimeException("Failed to create S3 KYC bucket", ex);
            }
        } catch (Exception e) {
            log.error("Error checking KYC bucket existence", e);
            throw new RuntimeException("Failed to check S3 KYC bucket existence", e);
        }
    }

    private void createSupplierTransactionUploadBucketIfNotExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder()
                    .bucket(supplierTransactionUploadBucketName)
                    .build());
            log.info("Supplier transaction upload bucket {} already exists", supplierTransactionUploadBucketName);
        } catch (NoSuchBucketException e) {
            try {
                s3Client.createBucket(CreateBucketRequest.builder()
                        .bucket(supplierTransactionUploadBucketName)
                        .build());
                log.info("Created supplier transaction upload bucket {}", supplierTransactionUploadBucketName);
            } catch (Exception ex) {
                log.error("Error creating supplier transaction upload bucket {}", supplierTransactionUploadBucketName, ex);
                throw new RuntimeException("Failed to create S3 supplier transaction upload bucket", ex);
            }
        } catch (Exception e) {
            log.error("Error checking supplier transaction upload bucket existence", e);
            throw new RuntimeException("Failed to check S3 supplier transaction upload bucket existence", e);
        }
    }

    private void createCollectionLedgerBucketIfNotExists() {
        try {
            s3Client.headBucket(HeadBucketRequest.builder()
                    .bucket(collectionLedgerBucketName)
                    .build());
            log.info("Collection Ledger bucket {} already exists", collectionLedgerBucketName);
        } catch (NoSuchBucketException e) {
            try {
                s3Client.createBucket(CreateBucketRequest.builder()
                        .bucket(collectionLedgerBucketName)
                        .build());
                log.info("Created Collection Ledger bucket {}", collectionLedgerBucketName);
            } catch (Exception ex) {
                log.error("Error creating Collection Ledger bucket {}", collectionLedgerBucketName, ex);
                throw new RuntimeException("Failed to create S3 Collection Ledger bucket", ex);
            }
        } catch (Exception e) {
            log.error("Error checking Collection Ledger bucket existence", e);
            throw new RuntimeException("Failed to check S3 Collection Ledger bucket existence", e);
        }
    }

    public String uploadBill(Long userId, String filename, byte[] content) {
        try {
            String s3Path = String.format("%d/%s/%s", userId, Instant.now().toEpochMilli(), filename);
            
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(bucketName)
                    .key(s3Path)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
            log.info("Successfully uploaded bill to S3: {}", s3Path);
            return s3Path;
        } catch (Exception e) {
            log.error("Error uploading bill to S3", e);
            throw new RuntimeException("Failed to upload bill to S3", e);
        }
    }

    public String uploadImage(String originalFilename, byte[] content, String contentType) {
        try {
            // Extract file extension
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }
            
            // Generate unique filename with UUID and timestamp
            String uniqueFilename = String.format("image_%s_%d%s", 
                    UUID.randomUUID().toString().replace("-", ""), 
                    Instant.now().toEpochMilli(), 
                    fileExtension);
            
            String s3Path = String.format("images/%s", uniqueFilename);
            
            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(invoiceBucketName)
                    .key(s3Path)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
            log.info("Successfully uploaded image to S3: {}", s3Path);
            return s3Path;
        } catch (Exception e) {
            log.error("Error uploading image to S3", e);
            throw new RuntimeException("Failed to upload image to S3", e);
        }
    }

    public String uploadKycDocument(Long userId, String originalFilename, byte[] content, String contentType) {
        try {
            // Extract file extension
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            // Generate unique filename with UUID and timestamp
            String uniqueFilename = String.format("kyc_%s_%d%s",
                    UUID.randomUUID().toString().replace("-", ""),
                    Instant.now().toEpochMilli(),
                    fileExtension);

            String s3Path = String.format("kyc/%d/%s", userId, uniqueFilename);

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(kycBucketName)
                    .key(s3Path)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
            log.info("Successfully uploaded KYC document to S3: {}", s3Path);
            return s3Path;
        } catch (Exception e) {
            log.error("Error uploading KYC document to S3", e);
            throw new RuntimeException("Failed to upload KYC document to S3", e);
        }
    }

    public String uploadSupplierTransactionFile(Long lenderId, String originalFilename, byte[] content, String contentType) {
        try {
            // Extract file extension
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            // Generate unique filename with UUID and timestamp
            String uniqueFilename = String.format("supplier_transaction_%s_%d%s",
                    UUID.randomUUID().toString().replace("-", ""),
                    Instant.now().toEpochMilli(),
                    fileExtension);

            String s3Path = String.format("supplier/%d/%s", lenderId, uniqueFilename);

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(supplierTransactionUploadBucketName)
                    .key(s3Path)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
            log.info("Successfully uploaded supplier transaction file to S3: {}", s3Path);
            return s3Path;
        } catch (Exception e) {
            log.error("Error uploading supplier transaction file to S3", e);
            throw new RuntimeException("Failed to upload supplier transaction file to S3", e);
        }
    }

    public String getImageUrl(String s3Path) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(invoiceBucketName)
                    .key(s3Path)
                    .build();

            GetObjectPresignRequest getObjectPresignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofHours(24)) // URL valid for 24 hours
                    .getObjectRequest(getObjectRequest)
                    .build();

            PresignedGetObjectRequest presignedGetObjectRequest = s3Presigner.presignGetObject(getObjectPresignRequest);
            String presignedUrl = presignedGetObjectRequest.url().toString();
            
            log.info("Generated pre-signed URL for S3 path: {}", s3Path);
            return presignedUrl;
        } catch (Exception e) {
            log.error("Error generating pre-signed URL for S3 path: {}", s3Path, e);
            // Fallback to public URL (though it might not be accessible)
            return String.format("https://%s.s3.amazonaws.com/%s", invoiceBucketName, s3Path);
        }
    }

    public String getKycDocumentUrl(String s3Path) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(kycBucketName)
                    .key(s3Path)
                    .build();

            GetObjectPresignRequest getObjectPresignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofHours(1)) // URL valid for 1 hour
                    .getObjectRequest(getObjectRequest)
                    .build();

            PresignedGetObjectRequest presignedGetObjectRequest = s3Presigner.presignGetObject(getObjectPresignRequest);
            String presignedUrl = presignedGetObjectRequest.url().toString();

            log.info("Generated pre-signed URL for KYC document S3 path: {}", s3Path);
            return presignedUrl;
        } catch (Exception e) {
            log.error("Error generating pre-signed URL for KYC document S3 path: {}", s3Path, e);
            // Fallback to public URL (though it might not be accessible)
            return String.format("https://%s.s3.amazonaws.com/%s", kycBucketName, s3Path);
        }
    }

    public String getSupplierTransactionFileUrl(String s3Path) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(supplierTransactionUploadBucketName)
                    .key(s3Path)
                    .build();

            GetObjectPresignRequest getObjectPresignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofHours(24)) // URL valid for 24 hours
                    .getObjectRequest(getObjectRequest)
                    .build();

            PresignedGetObjectRequest presignedGetObjectRequest = s3Presigner.presignGetObject(getObjectPresignRequest);
            String presignedUrl = presignedGetObjectRequest.url().toString();

            log.info("Generated pre-signed URL for supplier transaction file S3 path: {}", s3Path);
            return presignedUrl;
        } catch (Exception e) {
            log.error("Error generating pre-signed URL for supplier transaction file S3 path: {}", s3Path, e);
            // Fallback to public URL (though it might not be accessible)
            return String.format("https://%s.s3.amazonaws.com/%s", supplierTransactionUploadBucketName, s3Path);
        }
    }

    public String uploadCollectionLedgerDocument(Long collectionLedgerId, String originalFilename, byte[] content, String contentType) {
        try {
            // Extract file extension
            String fileExtension = "";
            if (originalFilename != null && originalFilename.contains(".")) {
                fileExtension = originalFilename.substring(originalFilename.lastIndexOf("."));
            }

            // Generate unique filename with UUID and timestamp
            String uniqueFilename = String.format("collection_%s_%d%s",
                    UUID.randomUUID().toString().replace("-", ""),
                    Instant.now().toEpochMilli(),
                    fileExtension);

            String s3Path = String.format("kyc/%d/%s", collectionLedgerId, uniqueFilename);

            PutObjectRequest putObjectRequest = PutObjectRequest.builder()
                    .bucket(collectionLedgerBucketName)
                    .key(s3Path)
                    .contentType(contentType)
                    .build();

            s3Client.putObject(putObjectRequest, RequestBody.fromBytes(content));
            log.info("Successfully uploaded Collection Ledger document to S3: {}", s3Path);
            return s3Path;
        } catch (Exception e) {
            log.error("Error uploading Collection Ledger document to S3", e);
            throw new RuntimeException("Failed to upload Collection Ledger document to S3", e);
        }
    }

    public String getCollectionLedgerDocumentUrl(String s3Path) {
        try {
            GetObjectRequest getObjectRequest = GetObjectRequest.builder()
                    .bucket(collectionLedgerBucketName)
                    .key(s3Path)
                    .build();

            GetObjectPresignRequest getObjectPresignRequest = GetObjectPresignRequest.builder()
                    .signatureDuration(Duration.ofHours(1)) // URL valid for 1 hour
                    .getObjectRequest(getObjectRequest)
                    .build();

            PresignedGetObjectRequest presignedGetObjectRequest = s3Presigner.presignGetObject(getObjectPresignRequest);
            String presignedUrl = presignedGetObjectRequest.url().toString();

            log.info("Generated pre-signed URL for Collection Ledger document S3 path: {}", s3Path);
            return presignedUrl;
        } catch (Exception e) {
            log.error("Error generating pre-signed URL for Collection Ledger document S3 path: {}", s3Path, e);
            // Fallback to public URL (though it might not be accessible)
            return String.format("https://%s.s3.amazonaws.com/%s", collectionLedgerBucketName, s3Path);
        }
    }
} 