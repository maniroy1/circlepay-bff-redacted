package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.app_enum.InvoiceStatusEnum;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.app_enum.RepaymentAttemptStatus;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CreatePaymentNewRequest;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CreatePaymentNewResponse;
import com.tapup.user_bff.dto.request.*;
import com.tapup.user_bff.dto.response.*;
import com.tapup.user_bff.model.LenderInvoice;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentAttempts;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.repository.LenderInvoiceRepository;
import com.tapup.user_bff.repository.RepaymentAttemptsRepository;
import com.tapup.user_bff.service.*;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.awt.*;
import java.awt.image.*;
import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.util.HashMap;
import java.util.Iterator;
import java.util.Map;
import javax.imageio.IIOImage;
import javax.imageio.ImageIO;
import javax.imageio.ImageWriteParam;
import javax.imageio.ImageWriter;
import javax.imageio.stream.ImageOutputStream;

import java.text.ParseException;
import java.time.ZoneId;
import java.time.ZonedDateTime;
import java.util.List;
import java.util.Optional;
import java.util.UUID;

import static com.tapup.user_bff.constants.ApplicationConstant.INTERNAL_ERROR_MESSAGE;
import static com.tapup.user_bff.constants.ApplicationConstant.USER_NOT_ACTIVE;

@RestController
@Slf4j
@RequestMapping("/payment")
public class PaymentController {

    private PaymentService paymentService;
    private final NachService nachService;
    private final HttpService httpService;
    private final ObjectMapper objectMapper;
    private final RepaymentScheduleService repaymentScheduleService;
    private final S3Service s3Service;
    private final GptVisionService gptVisionService;
    private final InvoiceProcessingService invoiceProcessingService;
    private final LenderInvoiceRepository lenderInvoiceRepository;
    private final LoanService loanService;
    private final UserService userService;
    private final EmailService emailService;
    
    @Autowired
    private HttpSession session;

    @Value("${enable.partner}")
    private String enabledPartner;

    @Autowired
    public PaymentController(PaymentService paymentService, NachService nachService, HttpService httpService, ObjectMapper objectMapper,
                             RepaymentScheduleService repaymentScheduleService, S3Service s3Service,
                             GptVisionService gptVisionService, InvoiceProcessingService invoiceProcessingService,
                             LenderInvoiceRepository lenderInvoiceRepository, LoanService loanService, UserService userService, EmailService emailService) {
        this.paymentService = paymentService;
        this.nachService = nachService;
        this.httpService = httpService;
        this.objectMapper = objectMapper;
        this.repaymentScheduleService = repaymentScheduleService;
        this.s3Service = s3Service;
        this.gptVisionService = gptVisionService;
        this.invoiceProcessingService = invoiceProcessingService;
        this.lenderInvoiceRepository = lenderInvoiceRepository;
        this.loanService = loanService;
        this.userService = userService;
        this.emailService = emailService;
    }

    @PostMapping("/createSchedule")
    public ResponseEntity createSchedule(@RequestBody ScheduleRequest request) {
        try {
            log.info("createSchedule controller started with phone Number : {} ", request.getPhoneNumber());
            ScheduleResponse response =  paymentService.initiateSchedule(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Payment Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (ParseException e) {
            log.error("createSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(500).body(e.getMessage());
        }
    }

    @PostMapping("/createNewSchedule")
    public ResponseEntity createNewSchedule(@RequestBody ScheduleRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            String requestJson = objectMapper.writeValueAsString(request);
            log.info("createNewSchedule controller started with request: {}", requestJson);

            ScheduleResponse response = null;
            String partner = !StringUtils.isEmpty(request.getPartner()) ? request.getPartner() : enabledPartner;

            partner = "CASHFREE";

            if(partner.equals(PartnerEnum.CASHFREE.name()))
                response = paymentService.initiateCashfreeReceiveSchedule(request, loggedInUserId, "pay");
            else if(partner.equals(PartnerEnum.DECENTRO.name()))
                response = paymentService.initiateDecentroReceiveSchedule(request, loggedInUserId, "pay", null);

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("createNewSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create New Payment Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (ParseException | JsonProcessingException e) {
            log.error("createNewSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create New Payment Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @PostMapping("/createNewScheduleDecentro")
    public ResponseEntity createNewScheduleDecentro(@RequestBody ScheduleRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            request.setAction("pay");
            
            String requestJson = objectMapper.writeValueAsString(request);
            log.info("createNewSchedule controller started with request: {}", requestJson);

            ScheduleResponse response = null;
            
            // Check for high-value payments that require Nach
            boolean requiresNach = false;
            if (request.getSchedulePaymentDtos() != null && !request.getSchedulePaymentDtos().isEmpty()) {
                for (var dto : request.getSchedulePaymentDtos()) {
                    if (dto.getAmount() != null && dto.getAmount() > 15000) {
                        log.info("High-value payment detected: {}. Using Nach service.", dto.getAmount());
                        requiresNach = true;
                        break;
                    }
                }
            }

            if (requiresNach) {
                // Use Nach service for high-value payments
                response = nachService.createNachSchedule(request, loggedInUserId);
            } else {
                // Use regular payment service for normal payments
                String partner = !StringUtils.isEmpty(request.getPartner()) ? request.getPartner() : enabledPartner;

                if(partner.equals(PartnerEnum.CASHFREE.name()))
                    response = paymentService.initiateCashfreeReceiveSchedule(request, loggedInUserId, "pay");
                else if(partner.equals(PartnerEnum.DECENTRO.name()))
                    response = paymentService.initiateDecentroReceiveSchedule(request, loggedInUserId, "pay", null);
            }

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("createNewSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Decentro Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (ParseException | JsonProcessingException e) {
            log.error("createNewSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Decentro Payment Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @PostMapping("/createReceiveSchedule")
    public ResponseEntity createReceiveSchedule(@RequestBody ScheduleRequest request) {
        try {

            String requestJson = objectMapper.writeValueAsString(request);
            log.info("CreateReceiveSchedule controller started with request: {}", requestJson);

            Long loggedInUserId = (Long) session.getAttribute("id");

            User user = userService.findById(loggedInUserId);
            if(user.getIsActive() == null || user.getIsActive().equals(Boolean.FALSE))
                return ResponseEntity.status(401).body(BaseResponse.builder().data(USER_NOT_ACTIVE).build());

            ScheduleResponse response = null;

            try {
                request.setLatitude((String) session.getAttribute("latitude"));
                request.setLongitude((String) session.getAttribute("longitude"));
            } catch (Exception ex) {
                log.error("createReceiveSchedule Error in tracking location: ", ex);
            }

            // Check for high-value payments that require Nach
            boolean requiresNach = false;
//            if (request.getSchedulePaymentDtos() != null && !request.getSchedulePaymentDtos().isEmpty()) {
//                for (var dto : request.getSchedulePaymentDtos()) {
//                    if (dto.getAmount() != null && dto.getAmount() > 15000) {
//                        log.info("High-value payment detected: {}. Using Nach service.", dto.getAmount());
//                        requiresNach = true;
//                        break;
//                    }
//                }
//            }

            if (requiresNach) {
                // Use Nach service for high-value payments
                request.setAction("receive");
                response = nachService.createNachSchedule(request, loggedInUserId);
            } else {
                // Use regular payment service for normal payments
                String partner = !StringUtils.isEmpty(request.getPartner()) ? request.getPartner() : enabledPartner;

                if(partner.equals(PartnerEnum.CASHFREE.name()) || request.getPhoneNumber().equalsIgnoreCase("0000000007"))
                    response = paymentService.initiateCashfreeReceiveSchedule(request, loggedInUserId, "receive");
                else if(partner.equals(PartnerEnum.DECENTRO.name()))
                    response = paymentService.initiateDecentroReceiveSchedule(request, loggedInUserId, "receive", null);
            }

            String responseJson = objectMapper.writeValueAsString(response);
            log.info("CreateReceiveSchedule controller end with response: {}", responseJson);

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("createReceiveSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Receive Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (ParseException | JsonProcessingException e) {
            log.error("createReceiveSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Receive Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

@PostMapping("/createQrRedirectSchedule")
    public ResponseEntity createQrReceiveSchedule(@RequestBody ScheduleRequest request) {
        try {
            log.info("createQrReceiveSchedule controller started  : {} ", request);
            ScheduleResponse response =  paymentService.initiateQRRedirectSchedule(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("createReceiveSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create QR Redirect Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (ParseException | JsonProcessingException e) {
            log.error("createReceiveSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create QR Redirect Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @PostMapping("/createTempSchedule")
    public ResponseEntity createTempSchedule(@RequestBody ScheduleRequest request) {
        try {
            log.info("createTempSchedule controller started with phone Number : {} ", request.getPhoneNumber());
            ScheduleResponse response =  paymentService.initiateNewSchedule(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("createTempSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Temp Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (ParseException | JsonProcessingException e) {
            log.error("createTempSchedule Error : ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create Temp Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @PostMapping("/testPay")
    public ResponseEntity tt(@RequestBody CreatePaymentNewRequest request) throws ApplicationException {

        String url = "https://sandbox.cashfree.com/pg/subscriptions/pay";

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", "REDACTED_CASHFREE_CLIENT_ID");
        builder.add("X-Client-Secret", "REDACTED_CASHFREE_CLIENT_SECRET");
        builder.add("content-type", "application/json");
        builder.add("x-api-version", "2023-08-01");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();


        ZonedDateTime indiaTime = ZonedDateTime.now(ZoneId.of("Asia/Kolkata"));

        ZonedDateTime tomorrowTime = indiaTime.plusDays(1);
        request.setPaymentScheduleDate(tomorrowTime.toOffsetDateTime());


        log.info("charge request : {} ", request);

        CreatePaymentNewResponse response = httpService.executePost(url, headers,
                request, new TypeReference<>() {
                });

        log.info("payment response : {} ", response);


        return ResponseEntity.ok(BaseResponse.builder().data(response).build());

    }

    @PostMapping("/sendOtp")
    public ResponseEntity sendOtp(@RequestBody PaymentSendOtpRequest request) {
        try {
            log.info("sendOtp controller started with phone Number : {} ", request.getPhoneNumber());
            SendOtpResponse response =  repaymentScheduleService.sendOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Send Transaction Update Phone OTP",
                    e,
                    "production-server-1",
                    "Production",
                    "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/verifyOtp")
    public ResponseEntity verifyOtp(@RequestBody VerifyOtpRequest request) {
        try {
            log.info("Verify otp controller started with phone Number : {} ", request.getPhoneNumber());
            PaymentVerifyOtpResponse response =  repaymentScheduleService.verifyOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Verify Transaction update Phone OTP",
                    e,
                    "production-server-1",
                    "Production",
                    "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/updateSchedule")
    public ResponseEntity updateSchedule(@RequestBody UpdateScheduleRequest request) {
        try {
            Long userId = (Long) session.getAttribute("id");
            log.info("Payment controller update schedule with repaymentScheduleId: {} to date: {} by user Id: {}",
                    request.getRepaymentScheduleId(), request.getScheduleOn(), userId);
            RepaymentSchedule response = repaymentScheduleService.updateSchedule(request, userId);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update Payment Schedule",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/uploadInvoice")
    public ResponseEntity uploadInvoice(@RequestParam("image") MultipartFile image) {
        try {
            Long userId = (Long) session.getAttribute("id");
            log.info("Payment controller uploadInvoice request - filename: {}, size: {} bytes, userId: {}", 
                    image.getOriginalFilename(), image.getSize(), userId);
            
            // Validate file
            if (image.isEmpty()) {
                throw new ApplicationException("Invoice image file is empty", HttpStatus.BAD_REQUEST);
            }
            
            // Validate file type
            String contentType = image.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new ApplicationException("File must be an image", HttpStatus.BAD_REQUEST);
            }


            log.info("image size : {} ", image.getSize() );

//            MultipartFile updatedFile = preprocessImageForVision(image);

            // Resize image to max 1400px on long side
//            MultipartFile resizedImage = resizeImage(image, 1400);
//            log.info("resized image size : {} ", resizedImage.getSize());
            
            // Log pixel dimensions
//            try {
//                BufferedImage bufferedImage = ImageIO.read(resizedImage.getInputStream());
//                if (bufferedImage != null) {
//                    log.info("resized image dimensions: {}x{} pixels", bufferedImage.getWidth(), bufferedImage.getHeight());
//                }
//            } catch (IOException e) {
//                log.warn("Could not read image dimensions: {}", e.getMessage());
//            }

            // Validate file size (max 10MB)
//            long maxSize = 5 * 1024 * 1024; // 5MB
//            if (image.getSize() > maxSize) {
//                throw new ApplicationException("Invoice image file size exceeds 5MB limit", HttpStatus.BAD_REQUEST);
//            }
            
         //   Map<String, Object> response = paymentService.uploadInvoice(resizedImage, userId);

            // Upload to S3
            String s3Path = s3Service.uploadImage(
                    image.getOriginalFilename(),
                    image.getBytes(),
                    image.getContentType()
            );

            // Create LenderInvoice entry
            LenderInvoice lenderInvoice = LenderInvoice.builder()
                    .lenderId(userId)
                    .invoiceUrl(s3Path)
                    .status(InvoiceStatusEnum.UPLOADED.name())
                    .build();
            lenderInvoice = lenderInvoiceRepository.save(lenderInvoice);
            log.info("Created LenderInvoice entry with ID: {} for user: {}", lenderInvoice.getId(), userId);

            // Start async processing of invoice data extraction and schedule creation
            invoiceProcessingService.processInvoiceAsync(lenderInvoice.getId(), userId);

            Map<String, Object> response = new HashMap<>();
            response.put("originalFilename", image.getOriginalFilename());
            response.put("size", image.getSize());
            response.put("contentType", image.getContentType());
            response.put("s3Path", s3Path);
            response.put("bucketName", "your-invoice-bucket");
            response.put("message", "Invoice uploaded successfully. Processing will continue asynchronously.");
            response.put("lenderInvoiceId", lenderInvoice.getId());

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upload Invoice",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error uploading invoice", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upload Invoice",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error uploading invoice: " + e.getMessage()).build());
        }
    }

    @PostMapping("/uploadInvoiceOcr")
    public ResponseEntity uploadInvoiceOcr(@RequestParam("image") MultipartFile image) {
        try {
            Long userId = (Long) session.getAttribute("id");
            log.info("Payment controller uploadInvoiceOcr request - filename: {}, size: {} bytes, userId: {}", 
                    image.getOriginalFilename(), image.getSize(), userId);
            
            // Validate file
            if (image.isEmpty()) {
                throw new ApplicationException("Invoice image file is empty", HttpStatus.BAD_REQUEST);
            }
            
            // Validate file type
            String contentType = image.getContentType();
            if (contentType == null || !contentType.startsWith("image/")) {
                throw new ApplicationException("File must be an image", HttpStatus.BAD_REQUEST);
            }

            log.info("image size : {} ", image.getSize());
            
            Map<String, Object> response = paymentService.uploadInvoiceOcr(image, userId);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upload Invoice OCR",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error uploading invoice with OCR", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upload Invoice OCR",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error uploading invoice with OCR: " + e.getMessage()).build());
        }
    }

    @PostMapping("/updateRemarks")
    public ResponseEntity updateRemarks(@RequestBody UpdateRemarksRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("Payment controller updateRemarks request - loanId: {}, remarks: {}, loggedInUserId: {}", 
                    request.getLoanId(), request.getRemarks(), loggedInUserId);
            
            // Validate request
            if (request.getLoanId() == null) {
                throw new ApplicationException("Loan ID cannot be null", HttpStatus.BAD_REQUEST);
            }
            
            if (StringUtils.isBlank(request.getRemarks())) {
                throw new ApplicationException("Remarks cannot be empty or null", HttpStatus.BAD_REQUEST);
            }
            
            // Fetch loan object
            Optional<Loans> optionalLoan = loanService.getLoansById(request.getLoanId());
            if (optionalLoan.isEmpty()) {
                throw new ApplicationException("Loan not found with ID: " + request.getLoanId(), HttpStatus.NOT_FOUND);
            }
            
            Loans loan = optionalLoan.get();
            
            // Authorization check: logged-in user should be lender of the loan OR logged-in user's owner is lender OR logged-in user's owner's child users contain lender
            boolean isAuthorized = false;
            
            try {
                // Check 1: logged-in user is the lender of the loan
                if (loan.getLenderId() != null && loan.getLenderId().equals(loggedInUserId)) {
                    isAuthorized = true;
                    log.debug("User {} is authorized as lender of loan {}", loggedInUserId, request.getLoanId());
                } else {
                    // Get logged-in user details
                    User loggedInUser = userService.findById(loggedInUserId);
                    if (loggedInUser != null && loggedInUser.getOwnerId() != null) {
                        // Check 2: logged-in user's owner is lender of loan
                        if (loan.getLenderId().equals(loggedInUser.getOwnerId())) {
                            isAuthorized = true;
                            log.debug("User {}'s owner {} is authorized as lender of loan {}", 
                                    loggedInUserId, loggedInUser.getOwnerId(), request.getLoanId());
                        } else {
                            // Check 3: logged-in user's owner's child users contain lender of loan
                            List<User> childUsers = userService.findByOwnerId(loggedInUser.getOwnerId());
                            boolean isLenderInChildUsers = childUsers.stream()
                                    .anyMatch(childUser -> childUser.getId().equals(loan.getLenderId()));
                            if (isLenderInChildUsers) {
                                isAuthorized = true;
                                log.debug("User {}'s owner's child user {} is authorized as lender of loan {}", 
                                        loggedInUserId, loan.getLenderId(), request.getLoanId());
                            }
                        }
                    }
                }
            } catch (Exception e) {
                log.error("Error checking lender authorization for loan: {}", request.getLoanId(), e);
            }
            
            if (!isAuthorized) {
                throw new ApplicationException("You are not authorized to update remarks for this loan", HttpStatus.FORBIDDEN);
            }
            
            // Update loan remarks
            loan.setLenderRemarks(request.getRemarks());
            Loans updatedLoan = loanService.saveLoansObj(loan);
            
            log.info("Successfully updated remarks for loan ID: {} by user: {}", request.getLoanId(), loggedInUserId);
            return ResponseEntity.ok(BaseResponse.builder().data(updatedLoan).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update Loan Remarks",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error updating loan remarks", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update Loan Remarks",
                e,
                "production-server-1",
                "Production",
                "PaymentController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error updating loan remarks: " + e.getMessage()).build());
        }
    }

    private MultipartFile resizeImage(MultipartFile originalImage, int maxSize) throws IOException {
        // Read the original image
        BufferedImage originalBufferedImage = ImageIO.read(originalImage.getInputStream());
        
        if (originalBufferedImage == null) {
            throw new IOException("Unable to read image file");
        }
        
        int originalWidth = originalBufferedImage.getWidth();
        int originalHeight = originalBufferedImage.getHeight();
        
        // Check if resizing is needed
        if (originalWidth <= maxSize && originalHeight <= maxSize) {
            return originalImage; // No resizing needed
        }
        
        // Calculate new dimensions while maintaining aspect ratio
        int newWidth, newHeight;
        if (originalWidth > originalHeight) {
            // Width is the longer side
            newWidth = maxSize;
            newHeight = (int) ((double) originalHeight * maxSize / originalWidth);
        } else {
            // Height is the longer side
            newHeight = maxSize;
            newWidth = (int) ((double) originalWidth * maxSize / originalHeight);
        }
        
        // Create resized image
        BufferedImage resizedImage = new BufferedImage(newWidth, newHeight, BufferedImage.TYPE_INT_RGB);
        Graphics2D graphics = resizedImage.createGraphics();
        graphics.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        graphics.setRenderingHint(RenderingHints.KEY_RENDERING, RenderingHints.VALUE_RENDER_QUALITY);
        graphics.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        graphics.drawImage(originalBufferedImage, 0, 0, newWidth, newHeight, null);
        graphics.dispose();
        
        // Convert back to byte array
        ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
        String formatName = getImageFormat(originalImage.getContentType());
        ImageIO.write(resizedImage, formatName, outputStream);
        byte[] resizedImageBytes = outputStream.toByteArray();
        outputStream.close();
        
        // Create new MultipartFile with resized image
        return new ResizedMultipartFile(
                originalImage.getName(),
                originalImage.getOriginalFilename(),
                originalImage.getContentType(),
                resizedImageBytes
        );
    }
    
    private String getImageFormat(String contentType) {
        if (contentType != null) {
            if (contentType.contains("png")) return "png";
            if (contentType.contains("gif")) return "gif";
            if (contentType.contains("bmp")) return "bmp";
        }
        return "jpg"; // Default to jpg
    }
    
    private static class ResizedMultipartFile implements MultipartFile {
        private final String name;
        private final String originalFilename;
        private final String contentType;
        private final byte[] content;

        public ResizedMultipartFile(String name, String originalFilename, String contentType, byte[] content) {
            this.name = name;
            this.originalFilename = originalFilename;
            this.contentType = contentType;
            this.content = content;
        }

        @Override
        public String getName() { return name; }

        @Override
        public String getOriginalFilename() { return originalFilename; }

        @Override
        public String getContentType() { return contentType; }

        @Override
        public boolean isEmpty() { return content.length == 0; }

        @Override
        public long getSize() { return content.length; }

        @Override
        public byte[] getBytes() { return content; }

        @Override
        public java.io.InputStream getInputStream() {
            return new ByteArrayInputStream(content);
        }

        @Override
        public void transferTo(java.io.File dest) throws IOException {
            java.nio.file.Files.write(dest.toPath(), content);
        }
    }


    // === Use THIS instead of preprocessImageForOCR() ===
    private MultipartFile preprocessImageForVision(MultipartFile originalImage) throws IOException {
        BufferedImage src = ImageIO.read(originalImage.getInputStream());
        if (src == null) throw new IOException("Unable to read image");

        // 1) Gentle anti-moiré: real Gaussian blur + only downscale if huge
        BufferedImage img = gaussianBlur(src, 0.8f);           // true Gaussian, sigma≈0.8
        img = clampLongSideWithHighThreshold(img, 1600, 2200); // downscale only if longSide>2200, then clamp≤1600

        // 2) Grayscale (no binarization)
        BufferedImage gray = toGrayscale(img);

        // 3) Global histogram equalization (boost contrast without killing fine digits)
        BufferedImage heq = equalizeHistogram(gray);

        // 4) Unsharp mask on grayscale (mild, after equalization)
        BufferedImage sharp = unsharpMask(heq, 1.2f, 1.0f, 3); // amount≈1.2, radius≈1.0, threshold≈3

        // 5) Encode JPEG @ quality ~0.78
        byte[] bytes = encodeJpeg(sharp, 0.78f);
        return new ResizedMultipartFile(
                originalImage.getName(),
                "vision_prepped_" + originalImage.getOriginalFilename(),
                "image/jpeg",
                bytes
        );
    }

    private BufferedImage toGrayscale(BufferedImage src) {
        BufferedImage g = new BufferedImage(src.getWidth(), src.getHeight(), BufferedImage.TYPE_BYTE_GRAY);
        Graphics2D g2 = g.createGraphics();
        g2.drawImage(src, 0, 0, null);
        g2.dispose();
        return g;
    }

    private BufferedImage clampLongSideWithHighThreshold(BufferedImage src, int clamp, int high) {
        int w = src.getWidth(), h = src.getHeight();
        int longSide = Math.max(w, h);
        double scale = 1.0;
        if (longSide > high) scale = (double) clamp / (double) longSide; // only shrink when it's really big
        else if (longSide > clamp) scale = (double) clamp / (double) longSide; // gentle clamp
        if (scale >= 0.999) return src;
        int nw = Math.max(1, (int) Math.round(w * scale));
        int nh = Math.max(1, (int) Math.round(h * scale));
        BufferedImage out = new BufferedImage(nw, nh, src.getType());
        Graphics2D g2 = out.createGraphics();
        g2.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BILINEAR);
        g2.drawImage(src, 0, 0, nw, nh, null);
        g2.dispose();
        return out;
    }

    private BufferedImage gaussianBlur(BufferedImage src, float sigma) {
        // true separable Gaussian using ConvolveOp
        int radius = Math.max(1, (int)Math.ceil(3f * sigma));
        float[] kernel1D = makeGaussian1D(radius, sigma);

        // horizontal
        Kernel kh = new Kernel(kernel1D.length, 1, kernel1D);
        ConvolveOp opH = new ConvolveOp(kh, ConvolveOp.EDGE_NO_OP, null);
        BufferedImage tmp = opH.filter(src, null);

        // vertical
        Kernel kv = new Kernel(1, kernel1D.length, kernel1D);
        ConvolveOp opV = new ConvolveOp(kv, ConvolveOp.EDGE_NO_OP, null);
        return opV.filter(tmp, null);
    }

    private float[] makeGaussian1D(int r, float sigma) {
        int size = 2 * r + 1;
        float[] k = new float[size];
        float s2 = 2f * sigma * sigma;
        float sum = 0f;
        for (int i = -r, idx = 0; i <= r; i++, idx++) {
            float v = (float)Math.exp(-(i*i)/s2);
            k[idx] = v; sum += v;
        }
        for (int i = 0; i < size; i++) k[i] /= sum;
        return k;
    }

    private BufferedImage equalizeHistogram(BufferedImage gray) {
        int w = gray.getWidth(), h = gray.getHeight();
        Raster r = gray.getRaster();
        WritableRaster outR = r.createCompatibleWritableRaster();
        int[] hist = new int[256];
        int[] px = new int[1];

        for (int y=0; y<h; y++) for (int x=0; x<w; x++) { r.getPixel(x,y,px); hist[px[0]]++; }
        int n = w*h;
        int[] cdf = new int[256];
        int cum = 0; for (int i=0;i<256;i++){ cum += hist[i]; cdf[i]=cum; }
        float minCdf = 0; for (int i=0;i<256;i++){ if (cdf[i]!=0){ minCdf=cdf[i]; break; } }

        int[] map = new int[256];
        for (int i=0;i<256;i++){
            float v = (cdf[i]-minCdf)/(n - minCdf);
            map[i] = Math.min(255, Math.max(0, Math.round(v*255f)));
        }
        for (int y=0; y<h; y++) for (int x=0; x<w; x++) { r.getPixel(x,y,px); px[0]=map[px[0]]; outR.setPixel(x,y,px); }
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        out.setData(outR);
        return out;
    }

    private BufferedImage unsharpMask(BufferedImage gray, float amount, float radius, int threshold) {
        BufferedImage blur = gaussianBlur(gray, radius);
        int w = gray.getWidth(), h = gray.getHeight();
        BufferedImage out = new BufferedImage(w, h, BufferedImage.TYPE_BYTE_GRAY);
        Raster gr = gray.getRaster(), br = blur.getRaster();
        WritableRaster or = out.getRaster();
        int[] gpx = new int[1], bpx = new int[1];

        for (int y=0;y<h;y++){
            for (int x=0;x<w;x++){
                gr.getPixel(x,y,gpx); br.getPixel(x,y,bpx);
                int diff = gpx[0]-bpx[0];
                int val = (Math.abs(diff) >= threshold) ? (int)Math.round(gpx[0] + amount*diff) : gpx[0];
                if (val<0) val=0; if (val>255) val=255;
                gpx[0]=val; or.setPixel(x,y,gpx);
            }
        }
        return out;
    }

    private byte[] encodeJpeg(BufferedImage img, float quality) throws IOException {
        ByteArrayOutputStream baos = new ByteArrayOutputStream();
        Iterator<ImageWriter> writers = ImageIO.getImageWritersByFormatName("jpg");
        ImageWriter writer = writers.next();
        ImageOutputStream ios = ImageIO.createImageOutputStream(baos);
        writer.setOutput(ios);
        ImageWriteParam param = writer.getDefaultWriteParam();
        if (param.canWriteCompressed()) {
            param.setCompressionMode(ImageWriteParam.MODE_EXPLICIT);
            param.setCompressionQuality(quality); // 0..1
        }
        writer.write(null, new IIOImage(img, null, null), param);
        ios.close(); writer.dispose();
        return baos.toByteArray();
    }


}
