package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.request.BusinessKycMasterRequest;
import com.tapup.user_bff.dto.request.BusinessTypeRequest;
import com.tapup.user_bff.dto.request.Discount.ValidateDiscount;
import com.tapup.user_bff.dto.request.admin.CreateAccountRequest;
import com.tapup.user_bff.dto.request.society.CreateSocietyFlatsRequest;
import com.tapup.user_bff.dto.request.society.CreateSocietyRequest;
import com.tapup.user_bff.dto.request.user.MapUserQrRequest;
import com.tapup.user_bff.dto.request.user.UpdateUserDetailsRequest;
import com.tapup.user_bff.dto.request.user.UserGetByQRReferenceRequest;
import com.tapup.user_bff.dto.response.GetUserDetailsResponse;
import com.tapup.user_bff.dto.response.TransactionDetailResponse;
import com.tapup.user_bff.dto.response.UserKycDetailsResponse;
import com.tapup.user_bff.model.AppInfo;
import com.tapup.user_bff.model.BusinessKycMaster;
import com.tapup.user_bff.model.BusinessType;
import com.tapup.user_bff.model.LenderInvoice;
import com.tapup.user_bff.model.LenderInvoicePrompt;
import com.tapup.user_bff.model.LenderUserMapping;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserQrMapping;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.repository.LenderInvoicePromptRepository;
import com.tapup.user_bff.repository.LenderInvoiceRepository;
import com.tapup.user_bff.repository.LenderUserMappingRepository;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.repository.RepaymentScheduleRepository;
import com.tapup.user_bff.service.AppInfoService;
import com.tapup.user_bff.service.BusinessTypeService;
import com.tapup.user_bff.service.S3Service;
import com.tapup.user_bff.service.SocietyService;
import com.tapup.user_bff.service.TransactionService;
import com.tapup.user_bff.service.UserKycDetailsService;
import com.tapup.user_bff.service.UserService;
import com.tapup.user_bff.utils.DiscountUtils;
import com.tapup.user_bff.utils.EmailService;
import io.swagger.v3.oas.annotations.Hidden;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.util.CollectionUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
import org.springframework.data.domain.Sort;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.tapup.user_bff.constants.ApplicationConstant.INTERNAL_ERROR_MESSAGE;
import static com.tapup.user_bff.constants.ApplicationConstant.SOCIETY_CATEGORY;

@Hidden
@RestController
@Slf4j
@RequestMapping("/planets/")
public class PublicController {


    private UserService userService;
    private TransactionService transactionService;
    private DiscountUtils discountUtils;
    private SocietyService societyService;
    private LoansRepository loansRepository;
    private AppInfoService appInfoService;
    private S3Service s3Service;
    private LenderInvoicePromptRepository lenderInvoicePromptRepository;
    private LenderInvoiceRepository lenderInvoiceRepository;
    private LenderUserMappingRepository lenderUserMappingRepository;
    private BusinessTypeService businessTypeService;
    private EmailService emailService;
    private RepaymentScheduleRepository repaymentScheduleRepository;
    private UserRepository userRepository;
    private UserKycDetailsService userKycDetailsService;

    @Autowired
    public PublicController(UserService userService,
                            TransactionService transactionService,
                            DiscountUtils discountUtils,
                            SocietyService societyService,
                            LoansRepository loansRepository,
                            AppInfoService appInfoService,
                            S3Service s3Service,
                            LenderInvoicePromptRepository lenderInvoicePromptRepository,
                            LenderInvoiceRepository lenderInvoiceRepository,
                            LenderUserMappingRepository lenderUserMappingRepository,
                            BusinessTypeService businessTypeService,
                            EmailService emailService,
                            RepaymentScheduleRepository repaymentScheduleRepository,
                            UserRepository userRepository,
                            UserKycDetailsService userKycDetailsService) {
        this.userService = userService;
        this.transactionService = transactionService;
        this.discountUtils = discountUtils;
        this.societyService = societyService;
        this.loansRepository = loansRepository;
        this.appInfoService = appInfoService;
        this.s3Service = s3Service;
        this.lenderInvoicePromptRepository = lenderInvoicePromptRepository;
        this.lenderInvoiceRepository = lenderInvoiceRepository;
        this.lenderUserMappingRepository = lenderUserMappingRepository;
        this.businessTypeService = businessTypeService;
        this.emailService = emailService;
        this.repaymentScheduleRepository = repaymentScheduleRepository;
        this.userRepository = userRepository;
        this.userKycDetailsService = userKycDetailsService;
    }


    @PostMapping("/mapQrUser")
    public ResponseEntity mapQRandUser(@RequestBody MapUserQrRequest request) {
        try {
            log.info("PublicController mapQrAndUser request : {}, {} ", request.getQrCode(), request.getPhoneNumber());
            UserQrMapping response =  userService.mapQRwithUser(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Map QR and User",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/getByReference")
    public ResponseEntity getUserByReference(@RequestBody UserGetByQRReferenceRequest request) throws JsonProcessingException {
        try {
            log.info("Public controller get user by qr reference... {} ", request);

            String url = request.getQrCode() != null ? request.getQrCode() : "";
            String[] parts = url.split("=");
            String code = parts.length > 1 ?  parts[1] : "";

            GetUserDetailsResponse response =  userService.getUserDetailsByReference(code);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get User By Reference",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/validateDiscount")
    public ResponseEntity validateDiscount(@RequestBody ValidateDiscount request) throws JsonProcessingException {
        try {
            log.info("Public controller validate discount... {} ", request);
            return ResponseEntity.ok(BaseResponse.builder().data(discountUtils.calculateDiscountedAmount(request.getPhoneNumber(),
                    request.getDiscountCode(), request.getAmount())).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Validate Discount",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/updateUserDetails")
    public ResponseEntity updateUserDetails(@RequestBody UpdateUserDetailsRequest request) throws JsonProcessingException {
        try {
            log.info("Public controller update user by phone Number... {} ", request);

            GetUserDetailsResponse response =  userService.updateUserDetailsByPhoneNumber(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update User Details",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/getTrx/{key}")
    public ResponseEntity getTransactionById(@PathVariable("key") String key) {
        try {
            log.info("get Transaction by key : {}", key);
            TransactionDetailResponse response =  transactionService.getTransactionDetailsByKey(key);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("getTransactionById Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Transaction By ID",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (JsonProcessingException e) {
            log.error("getTransactionById Error : ", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Get Transaction by Key",
                    e,
                    "production-server-1",
                    "Production",
                    "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR.value()).body(INTERNAL_ERROR_MESSAGE);
        }
    }


    @PostMapping("/createSocietyDetails")
    public ResponseEntity createSocietyDetails(@RequestBody CreateSocietyRequest request) {
        try {
            log.info("PublicController createSocietyDetails request : {}, {} ", request.getSocietyName(), request.getAdminId());

            User admin = userService.findById(request.getAdminId());

            if(StringUtils.isEmpty(admin.getCategory()) || !admin.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY))
                throw new ApplicationException("Admin category is not set to society", HttpStatus.BAD_REQUEST);

            return ResponseEntity.ok(BaseResponse.builder().data(societyService.createSocietyDetails(request)).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Society Details",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/createSocietyFlats")
    public ResponseEntity createSocietyFlats(@RequestBody CreateSocietyFlatsRequest request) {
        try {
            log.info("PublicController CreateSocietyFlats request : {}, {} ", request.getSocietyId(), request.getAdminId());

            User admin = userService.findById(request.getAdminId());

            if(StringUtils.isEmpty(admin.getCategory()) || !admin.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY))
                throw new ApplicationException("Admin category is not set to society", HttpStatus.BAD_REQUEST);

            return ResponseEntity.ok(BaseResponse.builder().data(societyService.createSocietyFlats(request)).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Society Flats",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/flats/upload")
    public ResponseEntity<List<List<String>>> uploadFlatsExcel(@RequestParam("file") MultipartFile file, @RequestParam("adminId") Long adminId, @RequestParam("societyId") Long societyId) {
        try {
            List<List<String>> excelData = societyService.readExcelFile(file, adminId, societyId);
            return ResponseEntity.ok(excelData);
        } catch (IOException e) {
            log.error("Error reading Excel file for flats upload", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Upload Flats Excel",
                    e,
                    "production-server-1",
                    "Production",
                    "PublicController"
            );
            return ResponseEntity.internalServerError().body(null);
        }
    }


    @PostMapping("/createAccount")
    public ResponseEntity createAccount(@RequestBody CreateAccountRequest request) {
        try {
            log.info("PublicController createAccount request : {}, {} ", request.getUsername(), request.getPassword());

            User admin = userService.findById(request.getUserId());

            return ResponseEntity.ok(BaseResponse.builder().data(societyService.createAccount(request)).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Account",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping(value = "/payments/download", produces = "application/octet-stream")
    public ResponseEntity<byte[]> downloadResidentsReport(@RequestParam Map<String, Object> queryParams) {
        log.info("PublicController download payments report controller... {} ", queryParams);
        try {
            ByteArrayInputStream stream =  transactionService.downloadPaidPayments(queryParams);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=payments.xlsx")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(stream.readAllBytes());

        } catch (ApplicationException e) {
            log.error("Error occurred ", e);
            throw new RuntimeException(e);
        }
    }

    @PostMapping("/banks/upload")
    public ResponseEntity<Boolean> uploadBankExcel(@RequestParam("file") MultipartFile file) {
        try {
            return ResponseEntity.ok(transactionService.readBankExcelFile(file));
        } catch (IOException e) {
            log.error("Error reading bank Excel file", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Upload Bank Excel",
                    e,
                    "production-server-1",
                    "Production",
                    "PublicController"
            );
            return ResponseEntity.internalServerError().body(null);
        }
    }

    @GetMapping("/updateTransactionMetadata")
    public ResponseEntity<String> updateTransactionMetadata() {
        try {
            log.info("Starting transaction metadata update process...");
            
            int updatedCount = 0;
            int processedCount = 0;
            
            // Create user cache to avoid redundant DB calls
            Map<Long, User> userCache = new HashMap<>();
            
            // Get all loans ordered by createdAt ASC
            Sort sort = Sort.by(Sort.Direction.ASC, "createdAt");
            Iterable<Loans> allLoans = loansRepository.findAll(sort);
            
            for (Loans loan : allLoans) {
                processedCount++;
                log.info("Processing loan ID: {}", loan.getId());
                
                // Skip if lenderName is already populated
                if (StringUtils.isNotEmpty(loan.getLenderName())) {
                    log.debug("Loan ID {} already has lenderName populated, skipping", loan.getId());
                    continue;
                }
                
                try {
                    // Get lender from cache or fetch and cache
                    User lender = userCache.get(loan.getLenderId());
                    if (lender == null) {
                        lender = userService.findById(loan.getLenderId());
                        userCache.put(loan.getLenderId(), lender);
                    }
                    
                    // Get borrower from cache or fetch and cache
                    User borrower = userCache.get(loan.getBorrowerId());
                    if (borrower == null) {
                        borrower = userService.findById(loan.getBorrowerId());
                        userCache.put(loan.getBorrowerId(), borrower);
                    }
                    
                    // Update loan with lender details
                    if (StringUtils.isNotEmpty(lender.getFirstName()) || StringUtils.isNotEmpty(lender.getLastName())) {
                        String lenderFullName = StringUtils.trim(
                            (StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") + 
                            " " + 
                            (StringUtils.isNotEmpty(lender.getLastName()) ? lender.getLastName() : "")
                        );
                        loan.setLenderName(lenderFullName);
                    }
                    
                    if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                        loan.setLenderPhoneNumber(lender.getPhoneNumber());
                    }
                    
                    // Update loan with borrower details
                    if (StringUtils.isNotEmpty(borrower.getFirstName()) || StringUtils.isNotEmpty(borrower.getLastName())) {
                        String borrowerFullName = StringUtils.trim(
                            (StringUtils.isNotEmpty(borrower.getFirstName()) ? borrower.getFirstName() : "") + 
                            " " + 
                            (StringUtils.isNotEmpty(borrower.getLastName()) ? borrower.getLastName() : "")
                        );
                        loan.setBorrowerName(borrowerFullName);
                    }
                    
                    if (StringUtils.isNotEmpty(borrower.getPhoneNumber())) {
                        loan.setBorrowerPhoneNumber(borrower.getPhoneNumber());
                    }
                    
                    if (StringUtils.isNotEmpty(borrower.getBusinessName())) {
                        loan.setBorrowerBusinessName(borrower.getBusinessName());
                    }
                    
                    // Handle lender owner details
                    if (lender.getIsOwner() != null && lender.getIsOwner()) {
                        // Lender is the owner, use lender's details
                        if (StringUtils.isNotEmpty(lender.getFirstName()) || StringUtils.isNotEmpty(lender.getLastName())) {
                            String ownerFullName = StringUtils.trim(
                                (StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") + 
                                " " + 
                                (StringUtils.isNotEmpty(lender.getLastName()) ? lender.getLastName() : "")
                            );
                            loan.setLenderOwnerName(ownerFullName);
                        }
                        
                        if (StringUtils.isNotEmpty(lender.getBusinessName())) {
                            loan.setLenderOwnerBusinessName(lender.getBusinessName());
                        }
                        
                        if (StringUtils.isNotEmpty(lender.getPhoneNumber())) {
                            loan.setLenderOwnerPhoneNumber(lender.getPhoneNumber());
                        }
                    } else if (lender.getOwnerId() != null) {
                        // Get lender owner from cache or fetch and cache
                        try {
                            User lenderOwner = userCache.get(lender.getOwnerId());
                            if (lenderOwner == null) {
                                lenderOwner = userService.findById(lender.getOwnerId());
                                userCache.put(lender.getOwnerId(), lenderOwner);
                            }
                            
                            if (StringUtils.isNotEmpty(lenderOwner.getFirstName()) || StringUtils.isNotEmpty(lenderOwner.getLastName())) {
                                String ownerFullName = StringUtils.trim(
                                    (StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "") + 
                                    " " + 
                                    (StringUtils.isNotEmpty(lenderOwner.getLastName()) ? lenderOwner.getLastName() : "")
                                );
                                loan.setLenderOwnerName(ownerFullName);
                            }
                            
                            if (StringUtils.isNotEmpty(lenderOwner.getBusinessName())) {
                                loan.setLenderOwnerBusinessName(lenderOwner.getBusinessName());
                            }
                            
                            if (StringUtils.isNotEmpty(lenderOwner.getPhoneNumber())) {
                                loan.setLenderOwnerPhoneNumber(lenderOwner.getPhoneNumber());
                            }
                        } catch (Exception e) {
                            log.warn("Could not fetch lender owner with ID {} for loan ID {}: {}", 
                                lender.getOwnerId(), loan.getId(), e.getMessage());
                        }
                    }
                    
                    // Save the updated loan
                    loansRepository.save(loan);
                    updatedCount++;
                    
                    // Log progress every 100 records
                    if (updatedCount % 100 == 0) {
                        log.info("Updated {} loans so far...", updatedCount);
                    }
                    
                } catch (Exception e) {
                    log.error("Error updating loan ID {}: {}", loan.getId(), e.getMessage());
                }
            }
            
            log.info("Transaction metadata update completed. Processed: {}, Updated: {}, Users cached: {}", 
                processedCount, updatedCount, userCache.size());
            
            return ResponseEntity.ok(BaseResponse.builder()
                .data("Transaction metadata update completed. Processed: " + processedCount + 
                      ", Updated: " + updatedCount + ", Users cached: " + userCache.size())
                .build().toString());
                
        } catch (Exception e) {
            log.error("Error in updateTransactionMetadata: ", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Update Transaction Metadata",
                    e,
                    "production-server-1",
                    "Production",
                    "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.builder()
                    .data("Error updating transaction metadata: " + e.getMessage())
                    .build().toString());
        }
    }

    @PostMapping("/appInfo")
    public ResponseEntity addAppInfo(@RequestParam String version, @RequestParam String appVersionCode, @RequestParam String osType) {
        try {
            log.info("PublicController addAppInfo request for version: {}, versionCode: {} and osType: {}", version, appVersionCode, osType);
            AppInfo appInfo = appInfoService.addAppInfo(version, appVersionCode, osType);
            return ResponseEntity.ok(BaseResponse.builder().data(appInfo).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Add App Info",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/appInfo")
    public ResponseEntity getActiveAppInfo(@RequestParam String osType) {
        try {
            log.info("PublicController getActiveAppInfo request for osType: {}", osType);
            AppInfo activeAppInfo = appInfoService.getActiveAppInfo(osType);
            return ResponseEntity.ok(BaseResponse.builder().data(activeAppInfo).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Active App Info",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/uploadImage")
    public ResponseEntity uploadImage(@RequestParam("image") MultipartFile image) {
        try {
            log.info("PublicController uploadImage request - filename: {}, size: {} bytes", 
                    image.getOriginalFilename(), image.getSize());
            
            // Validate file
            if (image.isEmpty()) {
                throw new ApplicationException("Image file is empty", HttpStatus.BAD_REQUEST);
            }
            
            // Validate file type
            String contentType = image.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new ApplicationException("File must be an image", HttpStatus.BAD_REQUEST);
            }
            
            // Validate file size (max 10MB)
            long maxSize = 10 * 1024 * 1024; // 10MB
            if (image.getSize() > maxSize) {
                throw new ApplicationException("Image file size exceeds 10MB limit", HttpStatus.BAD_REQUEST);
            }
            
            // Upload to S3
            String s3Path = s3Service.uploadImage(
                    image.getOriginalFilename(), 
                    image.getBytes(), 
                    image.getContentType()
            );
            
            String imageUrl = s3Service.getImageUrl(s3Path);
            
            Map<String, Object> response = new HashMap<>();
            response.put("originalFilename", image.getOriginalFilename());
            response.put("size", image.getSize());
            response.put("contentType", image.getContentType());
            response.put("s3Path", s3Path);
            response.put("presignedUrl", imageUrl);
            response.put("bucketName", "your-invoice-bucket");
            response.put("message", "Image uploaded successfully to S3");
            response.put("urlValidFor", "24 hours");
            
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
            
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upload Image",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (IOException e) {
            log.error("Error reading image file", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upload Image - Read File",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error reading image file: " + e.getMessage()).build());
        } catch (Exception e) {
            log.error("Error uploading image", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upload Image - General",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error uploading image: " + e.getMessage()).build());
        }
    }

    @PostMapping("/lenderInvoicePrompt")
    public ResponseEntity createOrUpdateLenderInvoicePrompt(@RequestBody Map<String, Object> request) {
        try {
            // Extract values from request
            Long lenderId = request.get("lenderId") != null ? Long.valueOf(request.get("lenderId").toString()) : null;
            String prompt = request.get("prompt") != null ? request.get("prompt").toString() : null;
            
            log.info("PublicController createOrUpdateLenderInvoicePrompt request - lenderId: {}, prompt length: {}", 
                    lenderId, prompt != null ? prompt.length() : 0);
            
            // Validate input
            if (lenderId == null) {
                throw new ApplicationException("Lender ID is required", HttpStatus.BAD_REQUEST);
            }
            
            if (StringUtils.isEmpty(prompt)) {
                throw new ApplicationException("Prompt is required", HttpStatus.BAD_REQUEST);
            }
            
            if (prompt.length() > 2500) {
                throw new ApplicationException("Prompt cannot exceed 2500 characters", HttpStatus.BAD_REQUEST);
            }
            
            // Check if record already exists
            LenderInvoicePrompt existingPrompt = lenderInvoicePromptRepository.findByLenderId(lenderId).orElse(null);
            
            LenderInvoicePrompt lenderInvoicePrompt;
            if (existingPrompt != null) {
                // Update existing record
                existingPrompt.setPrompt(prompt);
                lenderInvoicePrompt = lenderInvoicePromptRepository.save(existingPrompt);
                log.info("Updated existing lender invoice prompt for lender ID: {}", lenderId);
            } else {
                // Create new record
                lenderInvoicePrompt = LenderInvoicePrompt.builder()
                        .lenderId(lenderId)
                        .prompt(prompt)
                        .build();
                lenderInvoicePrompt = lenderInvoicePromptRepository.save(lenderInvoicePrompt);
                log.info("Created new lender invoice prompt for lender ID: {}", lenderId);
            }
            
            return ResponseEntity.ok(BaseResponse.builder().data(lenderInvoicePrompt).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create/Update Lender Invoice Prompt",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error creating/updating lender invoice prompt", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create/Update Lender Invoice Prompt",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error creating/updating lender invoice prompt: " + e.getMessage()).build());
        }
    }

    @GetMapping("/lenderInvoice/{id}")
    public ResponseEntity getLenderInvoiceById(@PathVariable Long id) {
        try {
            log.info("PublicController getLenderInvoiceById request - id: {}", id);
            
            // Validate input
            if (id == null) {
                throw new ApplicationException("Lender Invoice ID is required", HttpStatus.BAD_REQUEST);
            }
            
            // Find lender invoice by primary ID
            Optional<LenderInvoice> optionalLenderInvoice = lenderInvoiceRepository.findById(id);
            
            if (optionalLenderInvoice.isEmpty()) {
                throw new ApplicationException("Lender invoice not found for ID: " + id, HttpStatus.NOT_FOUND);
            }
            
            LenderInvoice lenderInvoice = optionalLenderInvoice.get();
            
            // Create response map with lender invoice details
            Map<String, Object> response = new HashMap<>();
            response.put("id", lenderInvoice.getId());
            response.put("lenderId", lenderInvoice.getLenderId());
            response.put("loanId", lenderInvoice.getLoanId());
            response.put("invoiceNumber", lenderInvoice.getInvoiceNumber());
            response.put("borrowerPhoneNumber", lenderInvoice.getBorrowerPhoneNumber());
            response.put("borrowerBusinessName", lenderInvoice.getBorrowerBusinessName());
            response.put("invoiceDate", lenderInvoice.getInvoiceDate());
            response.put("invoiceAmount", lenderInvoice.getInvoiceAmount());
            response.put("status", lenderInvoice.getStatus());
            
            // Generate public URL for invoice image if available
            if (StringUtils.isNotEmpty(lenderInvoice.getInvoiceUrl())) {
                try {
                    String publicUrl = s3Service.getImageUrl(lenderInvoice.getInvoiceUrl());
                    response.put("invoiceImageUrl", publicUrl);
                    log.info("Generated public URL for lender invoice ID: {}", lenderInvoice.getId());
                } catch (Exception e) {
                    log.warn("Failed to generate public URL for invoice image, lender invoice ID: {}", lenderInvoice.getId(), e);
                    response.put("invoiceImageUrl", null);
                }
            } else {
                response.put("invoiceImageUrl", null);
            }
            
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Lender Invoice By ID",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error fetching lender invoice for ID: {}", id, e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Lender Invoice By ID",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error fetching lender invoice: " + e.getMessage()).build());
        }
    }

    @GetMapping("/owners")
    public ResponseEntity getOwnerUsers() {
        try {
            log.info("PublicController getOwnerUsers request");
            
            List<User> ownerUsers = userService.findByIsOwnerTrue();
            
            return ResponseEntity.ok(BaseResponse.builder().data(ownerUsers).build());

        } catch (Exception e) {
            log.error("Error fetching owner users", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Owner Users",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error fetching owner users: " + e.getMessage()).build());
        }
    }

    @PostMapping("/businessType")
    public ResponseEntity createBusinessType(@RequestBody BusinessTypeRequest request) {
        try {
            log.info("PublicController createBusinessType request - type: {}, identifier: {}", 
                    request.getType(), request.getIdentifier());
            
            BusinessType businessType = businessTypeService.createBusinessType(request);
            
            return ResponseEntity.ok(BaseResponse.builder().data(businessType).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Business Type",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error creating business type", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Business Type",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error creating business type: " + e.getMessage()).build());
        }
    }

    @PostMapping("/createBusinessKycMaster")
    public ResponseEntity createBusinessKycMaster(@RequestBody BusinessKycMasterRequest request) {
        try {
            log.info("PublicController createBusinessKycMaster request - businessTypeId: {}, identifier: {}", 
                    request.getBusinessTypeId(), request.getIdentifier());
            
            BusinessKycMaster businessKycMaster = businessTypeService.createBusinessKycMaster(request);
            
            return ResponseEntity.ok(BaseResponse.builder().data(businessKycMaster).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Business KYC Master",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error creating business KYC master", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Business KYC Master",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error creating business KYC master: " + e.getMessage()).build());
        }
    }

    @PostMapping("/lenderMapping/upload")
    public ResponseEntity uploadLenderMappingExcel(@RequestParam("file") MultipartFile file) {
        try {
            log.info("PublicController uploadLenderMappingExcel request - filename: {}, size: {} bytes", 
                    file.getOriginalFilename(), file.getSize());

            Long lenderId = 117L;
            User lender = userService.findById(lenderId);
            User lenderOwner = null;

            if((lender.getIsOwner() == null || lender.getIsOwner() == Boolean.FALSE) && lender.getOwnerId() != null) {
                lenderOwner = userService.findById(lender.getOwnerId());
            }
            
            // Validate file
            if (file.isEmpty()) {
                throw new ApplicationException("Excel file is empty", HttpStatus.BAD_REQUEST);
            }
            
            // Validate file type
            String contentType = file.getContentType();
            if (contentType == null || (!contentType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") && 
                                        !contentType.equals("application/vnd.ms-excel"))) {
                throw new ApplicationException("File must be an Excel file (.xlsx or .xls)", HttpStatus.BAD_REQUEST);
            }
            
            // Validate file size (max 10MB)
            long maxSize = 10 * 1024 * 1024; // 10MB
            if (file.getSize() > maxSize) {
                throw new ApplicationException("Excel file size exceeds 10MB limit", HttpStatus.BAD_REQUEST);
            }
            
            int processedCount = 0;
            int createdCount = 0;
            int skippedCount = 0;

            // Determine lender attributes - use lenderOwner if exists, otherwise use lender
            String mappingLenderName;
            String mappingLenderPhoneNumber;

            if (lenderOwner != null) {
                mappingLenderName = (StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "") +
                        (StringUtils.isNotEmpty(lenderOwner.getLastName()) ? " " + lenderOwner.getLastName() : "");
                mappingLenderName = mappingLenderName.trim();
                mappingLenderPhoneNumber = lenderOwner.getPhoneNumber();
            } else {
                mappingLenderName = (StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") +
                        (StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : "");
                mappingLenderName = mappingLenderName.trim();
                mappingLenderPhoneNumber = lender.getPhoneNumber();
            }
            
            try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
                Sheet sheet = workbook.getSheetAt(0);
                
                // Skip header row and process data rows
                for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                    Row row = sheet.getRow(i);
                    if (row == null) continue;
                    
                    processedCount++;

                    if(processedCount > 3)
                        break;

                    try {
                        // Read columns based on header mapping:
                        // Sr No, Coll Date, Salesperson, Bill No, Bill Date, Party HUL Code, Party Name, Bill Type, Days
                        Cell partyNameCell = row.getCell(6); // Party Name column (index 6)
                        Cell daysCell = row.getCell(8); // Days column (index 8)
                        
                        if (partyNameCell == null) {
                            log.warn("Row {} missing required data (Party Name or Days), skipping", i + 1);
                            skippedCount++;
                            break;
                        }
                        
                        String partyName = getCellValueAsString(partyNameCell);
                        int days = daysCell != null ? (int) daysCell.getNumericCellValue() : 0;
                        
                        if (StringUtils.isEmpty(partyName)) {
                            log.warn("Row {} has empty Party Name, skipping", i + 1);
                            skippedCount++;
                            continue;
                        }

                        // Create LenderUserMapping entry
                        LenderUserMapping mapping = LenderUserMapping.builder()
                                .lenderId(lenderId) // Fixed lender ID as per requirement
                                .borrowerId(null) // Will be null for bulk upload
                                .borrowerName(null)
                                .borrowerPhoneNumber(null)
                                .borrowerBusinessName(partyName)
                                .borrowerOwnBusinessName(partyName)
                                .lenderName(mappingLenderName)
                                .lenderPhoneNumber(mappingLenderPhoneNumber)
                                .build();

                        // Skip if days is 0
                        if (days != 0) {
                            mapping.setTenor("OneTime");
                            mapping.setInstallments(1);
                            mapping.setPayAfter(days);
                        }

                        log.info("Mapping : {}  - {} ", mapping.getBorrowerBusinessName(), mapping.getPayAfter() );
                        lenderUserMappingRepository.save(mapping);
                        createdCount++;

                    } catch (Exception e) {
                        log.error("Error processing row {}: {}", i + 1, e.getMessage());
                        skippedCount++;
                    }
                }
            }
            
            Map<String, Object> response = new HashMap<>();
            response.put("message", "Excel file processed successfully");
            response.put("totalRowsProcessed", processedCount);
            response.put("entriesCreated", createdCount);
            response.put("entriesSkipped", skippedCount);
            response.put("filename", file.getOriginalFilename());
            
            log.info("Excel processing completed - Processed: {}, Created: {}, Skipped: {}", 
                    processedCount, createdCount, skippedCount);
            
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
            
        } catch (ApplicationException e) {
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (IOException e) {
            log.error("Error reading Excel file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error reading Excel file: " + e.getMessage()).build());
        } catch (Exception e) {
            log.error("Error processing Excel file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error processing Excel file: " + e.getMessage()).build());
        }
    }
    
    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    return String.valueOf((long) cell.getNumericCellValue());
                }
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return "";
        }
    }

    @GetMapping("/testPaymentReceipt/{loanId}")
    public ResponseEntity testPaymentReceiptEmail(@PathVariable Long loanId) {
        try {
            log.info("PublicController testPaymentReceiptEmail request - loanId: {}", loanId);

            // Validate input
            if (loanId == null) {
                throw new ApplicationException("Loan ID is required", HttpStatus.BAD_REQUEST);
            }

            // Find loan by ID
            Optional<Loans> optionalLoan = loansRepository.findById(loanId);
            if (optionalLoan.isEmpty()) {
                throw new ApplicationException("Loan not found for ID: " + loanId, HttpStatus.NOT_FOUND);
            }

            Loans loan = optionalLoan.get();

            // Fetch borrower and lender users
            User borrower = userService.findById(loan.getBorrowerId());
            User lender = userService.findById(loan.getLenderId());

            // Check if borrower has email
            if (StringUtils.isEmpty(borrower.getEmail())) {
                throw new ApplicationException("Borrower does not have an email address", HttpStatus.BAD_REQUEST);
            }

            // Get lender owner if exists, otherwise use lender
            User lenderOwner = lender;
            if (lender.getOwnerId() != null) {
                Optional<User> lenderOwnerOpt = userRepository.findById(lender.getOwnerId());
                if (lenderOwnerOpt.isPresent()) {
                    lenderOwner = lenderOwnerOpt.get();
                }
            }

            String lenderOwnerBusinessName = StringUtils.isNotEmpty(lenderOwner.getBusinessName())
                ? lenderOwner.getBusinessName()
                : (StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "Distributor");

            String borrowerName = (StringUtils.isNotEmpty(borrower.getFirstName()) ? borrower.getFirstName() : "") +
                (StringUtils.isNotEmpty(borrower.getLastName()) ? " " + borrower.getLastName() : "");
            borrowerName = borrowerName.trim();

            String borrowerBusinessName = StringUtils.isNotEmpty(borrower.getBusinessName())
                ? borrower.getBusinessName()
                : borrowerName;

            // Format receipt code as CP + date + repayment schedule ID
            LocalDate paymentDate = LocalDate.now();

            String receiptCode = String.format("CP%s%05d",
                paymentDate.format(java.time.format.DateTimeFormatter.ofPattern("yyyyMMdd")),
                loan.getId());

            // Format payment date
            String formattedPaymentDate = paymentDate.format(
                java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy", java.util.Locale.ENGLISH));

            // Calculate total amount by summing repaymentAmountExpected of all repayment schedules
            // Exclude repayment schedules where isTokenPayment is not null and is true
            List<RepaymentSchedule> allRepaymentSchedules = repaymentScheduleRepository.findByLoanId(loan.getId());
            BigDecimal totalAmount = allRepaymentSchedules.stream()
                    .filter(rs -> rs.getIsTokenPayment() == null || !rs.getIsTokenPayment())
                    .map(RepaymentSchedule::getRepaymentAmountExpected)
                    .filter(amount -> amount != null)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Format amount
            String formattedAmount = String.format("%.2f", totalAmount);

            // Invoice reference - use loan ID
            String invoiceReference = "";

            if(StringUtils.isNotEmpty(loan.getLenderRemarks()))
                invoiceReference = loan.getLenderRemarks();

            // Payment method - UPI by default for Decentro
            String merchantUpiCode = StringUtils.isNotEmpty(loan.getBorrowerUpi())
                ? loan.getBorrowerUpi() : "UPI";

            // Prepare email template data
            Map<String, Object> templateModel = new HashMap<>();
            templateModel.put("receiptCode", receiptCode);
            templateModel.put("amount", formattedAmount);
            templateModel.put("lenderOwnerBusinessName", lenderOwnerBusinessName);
            templateModel.put("paymentDate", formattedPaymentDate);
            templateModel.put("merchantUpiCode", "UPI (" + merchantUpiCode + ")");
            templateModel.put("invoiceReference", invoiceReference);
            templateModel.put("borrowerBusinessName", borrowerBusinessName);

            // Send payment receipt email with PDF attachment
            String subject = "Payment Receipt - " + receiptCode;

            // Add BCC emails
            String[] bccEmails = {"ops@example.com"};

            // Generate PDF filename
            String pdfFileName = "Payment-Receipt-" + receiptCode + ".pdf";

            emailService.sendEmailWithTemplateAndPdfAttachment(
                "developer@example.com",
                subject,
                "merchant-payment-paid-template-new",  // Email body template (new design)
                "merchant-payment-paid-pdf-attachment",  // PDF attachment template (old design)
                templateModel,  // Template model for email body
                templateModel,  // Template model for PDF attachment (same data)
                pdfFileName,
                bccEmails
            );

            log.info("Test payment receipt email with PDF attachment sent to borrower {} at email: {}", borrower.getId(), borrower.getEmail());

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Test payment receipt email sent successfully");
            response.put("loanId", loanId);
            response.put("borrowerEmail", borrower.getEmail());
            response.put("receiptCode", receiptCode);
            response.put("amount", formattedAmount);

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());

        } catch (ApplicationException e) {
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error sending test payment receipt email for loan ID: {}", loanId, e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Test Payment Receipt Email",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.builder().data("Error sending test payment receipt email: " + e.getMessage()).build());
        }
    }

    @GetMapping("/getUserKycDocuments/{userId}")
    public ResponseEntity getUserKycDocuments(@PathVariable Long userId) {
        try {
            log.info("PublicController getUserKycDocuments request - userId: {}", userId);

            // Validate input
            if (userId == null) {
                throw new ApplicationException("User ID is required", HttpStatus.BAD_REQUEST);
            }

            // Get KYC documents with signed URLs from service
            List<UserKycDetailsResponse> kycDocuments = userKycDetailsService.getUserKycDetailsWithSignedUrls(userId);

            return ResponseEntity.ok(BaseResponse.builder().data(kycDocuments).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get User KYC Documents",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error fetching KYC documents for user ID: {}", userId, e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get User KYC Documents",
                e,
                "production-server-1",
                "Production",
                "PublicController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                .body(BaseResponse.builder().data("Error fetching user KYC documents: " + e.getMessage()).build());
        }
    }


    @PostMapping("/lenderMapping/mapPartyCode")
    public ResponseEntity uploadLenderMappingPartyCodeExcel(@RequestParam("file") MultipartFile file) {
        try {
            log.info("PublicController uploadLenderMappingPartyCodeExcel request - filename: {}, size: {} bytes",
                    file.getOriginalFilename(), file.getSize());

            Long lenderId = 294L;
            User lender = userService.findById(lenderId);
            User lenderOwner = null;

            if((lender.getIsOwner() == null || lender.getIsOwner() == Boolean.FALSE) && lender.getOwnerId() != null) {
                lenderOwner = userService.findById(lender.getOwnerId());
            }

            // Determine lender attributes - use lenderOwner if exists, otherwise use lender
            String mappingLenderName;
            String mappingLenderPhoneNumber;

            if (lenderOwner != null) {
                mappingLenderName = (StringUtils.isNotEmpty(lenderOwner.getFirstName()) ? lenderOwner.getFirstName() : "") +
                        (StringUtils.isNotEmpty(lenderOwner.getLastName()) ? " " + lenderOwner.getLastName() : "");
                mappingLenderName = mappingLenderName.trim();
                mappingLenderPhoneNumber = lenderOwner.getPhoneNumber();
            } else {
                mappingLenderName = (StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "") +
                        (StringUtils.isNotEmpty(lender.getLastName()) ? " " + lender.getLastName() : "");
                mappingLenderName = mappingLenderName.trim();
                mappingLenderPhoneNumber = lender.getPhoneNumber();
            }

            // Validate file
            if (file.isEmpty()) {
                throw new ApplicationException("Excel file is empty", HttpStatus.BAD_REQUEST);
            }

            // Validate file type
            String contentType = file.getContentType();
            if (contentType == null || (!contentType.equals("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet") &&
                    !contentType.equals("application/vnd.ms-excel"))) {
                throw new ApplicationException("File must be an Excel file (.xlsx or .xls)", HttpStatus.BAD_REQUEST);
            }

            // Validate file size (max 10MB)
            long maxSize = 10 * 1024 * 1024; // 10MB
            if (file.getSize() > maxSize) {
                throw new ApplicationException("Excel file size exceeds 10MB limit", HttpStatus.BAD_REQUEST);
            }

            int processedCount = 0;
            int createdCount = 0;
            int skippedCount = 0;

            int updatedCount = 0;


            try (Workbook workbook = new XSSFWorkbook(file.getInputStream())) {
                Sheet sheet = workbook.getSheetAt(0);

                // Skip header row and process data rows
                for (int i = 1; i <= sheet.getLastRowNum(); i++) {
                    Row row = sheet.getRow(i);
                    if (row == null) continue;
                    processedCount++;
                    try {
                        Cell partyCodeCell = row.getCell(2); // Party Name column (index 6)
                        Cell partyNameCell = row.getCell(4); // Days column (index 8)
                        Cell partyAddressCell = row.getCell(6);

                        if (partyNameCell == null) {
                            log.warn("Row {} missing required data (Party Name or Days), skipping", i + 1);
                            skippedCount++;
                            break;
                        }

                        String partyName = getCellValueAsString(partyNameCell);
                        String partyCode = getCellValueAsString(partyCodeCell);
                        String partyAddress = getCellValueAsString(partyAddressCell);



//                        List<LenderUserMapping> lenderUserMappings = lenderUserMappingRepository.findByLenderIdAndBorrowerBusinessName(lenderId, partyName);
//
//                        if(!CollectionUtils.isEmpty(lenderUserMappings)) {
//                            for(LenderUserMapping mappingUser : lenderUserMappings) {
//                                mappingUser.setPartyCode(partyCode);
//                                lenderUserMappingRepository.save(mappingUser);
//                                updatedCount++;
//                            }
//                        }
//                        else {
//                            log.info("Not Found Mapping : {}  - {} - {}", partyName, partyCode, processedCount);

                            // Create LenderUserMapping entry
                            LenderUserMapping mapping = LenderUserMapping.builder()
                                    .lenderId(lenderId) // Fixed lender ID as per requirement
                                    .borrowerId(null) // Will be null for bulk upload
                                    .borrowerName(null)
                                    .borrowerPhoneNumber(null)
                                    .borrowerBusinessName(partyName)
                                    .borrowerOwnBusinessName(partyName)
                                    .lenderName(mappingLenderName)
                                    .lenderPhoneNumber(mappingLenderPhoneNumber)
                                    .partyCode(partyCode)
                                    .address(partyAddress)
                                    .build();

                                mapping.setTenor("OneTime");
                                mapping.setInstallments(1);
                                mapping.setPayAfter(10);

                            log.info("Mapping : {}  - {} ", mapping.getBorrowerBusinessName(), mapping.getPayAfter() );
                            lenderUserMappingRepository.save(mapping);
                            createdCount++;

//                        }
//
                      //  log.info("Mapping : {}  - {} - {}", partyName, partyCode, processedCount);

                    } catch (Exception e) {
                        log.error("Error processing row {}: {}", i + 1, e.getMessage());
                        skippedCount++;
                    }
                }
            }

            Map<String, Object> response = new HashMap<>();
            response.put("message", "Excel file processed successfully");
            response.put("totalRowsProcessed", processedCount);
            response.put("entriesCreated", createdCount);
            response.put("entriesSkipped", skippedCount);
            response.put("filename", file.getOriginalFilename());
            response.put("updatedCount", updatedCount);

            log.info("Excel processing completed - Processed: {}, Created: {}, Skipped: {}",
                    processedCount, createdCount, skippedCount);

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());

        } catch (ApplicationException e) {
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (IOException e) {
            log.error("Error reading Excel file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error reading Excel file: " + e.getMessage()).build());
        } catch (Exception e) {
            log.error("Error processing Excel file", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error processing Excel file: " + e.getMessage()).build());
        }
    }


}
