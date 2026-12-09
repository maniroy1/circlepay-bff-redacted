package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.constants.ApplicationConstant;
import com.tapup.user_bff.dto.request.PartialKycUpdateRequest;
import com.tapup.user_bff.dto.request.user.UserTokenRequest;
import com.tapup.user_bff.dto.response.BillCategoryResponse;
import com.tapup.user_bff.dto.request.UserKycDetailsRequest;
import com.tapup.user_bff.dto.response.BusinessTypeWithKycResponse;
import com.tapup.user_bff.dto.response.GetUserDetailsResponse;
import com.tapup.user_bff.dto.response.PartialKycUpdateResponse;
import com.tapup.user_bff.dto.response.UserBonusResponse;
import com.tapup.user_bff.dto.response.UtilityBillAttributeResponse;
import com.tapup.user_bff.model.UserFcmToken;
import com.tapup.user_bff.model.UserKycDetails;
import com.tapup.user_bff.model.program.UserBonus;
import com.tapup.user_bff.service.BusinessTypeService;
import com.tapup.user_bff.service.UserBonusService;
import com.tapup.user_bff.service.UserKycDetailsService;
import com.tapup.user_bff.service.UserService;
import com.tapup.user_bff.utils.EmailService;
import org.springframework.web.multipart.MultipartFile;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;

import static com.tapup.user_bff.constants.ApplicationConstant.CATEGORY_MAP;
import static com.tapup.user_bff.constants.ApplicationConstant.INTERNAL_ERROR_MESSAGE;
import com.tapup.user_bff.app_enum.BonusStatus;

@RestController
@Slf4j
@RequestMapping("/user")
public class UserController {

    private UserService userService;
    private final UserBonusService userBonusService;
    private final BusinessTypeService businessTypeService;
    private final UserKycDetailsService userKycDetailsService;
    private final EmailService emailService;

    @Autowired
    private HttpSession session;


    @Autowired
    public UserController(UserService userService, UserBonusService userBonusService, BusinessTypeService businessTypeService,
                         UserKycDetailsService userKycDetailsService, EmailService emailService) {
        this.userService = userService;
        this.userBonusService = userBonusService;
        this.businessTypeService = businessTypeService;
        this.userKycDetailsService = userKycDetailsService;
        this.emailService = emailService;
    }


    @PostMapping("/updatePartialKyc")
    public ResponseEntity updatePartialKyc(@RequestBody PartialKycUpdateRequest request) {
        try {
            log.info("UserController updatePartialKyc email : {} ", request);
            Long id = (Long) session.getAttribute("id");
            PartialKycUpdateResponse response =  userService.updatePartialKyc(request, id);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update Partial KYC",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/getByPhoneNumber/{phoneNumber}")
    public ResponseEntity getUserByPhoneNumber(@PathVariable("phoneNumber") String phoneNumber) throws JsonProcessingException {
        try {
            log.info("UserController getUserByPhoneNumber phoneNumber : {} ", phoneNumber);
            Long id = (Long) session.getAttribute("id");
            GetUserDetailsResponse response =  userService.getUserDetails(phoneNumber, id);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get User By Phone Number",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/getMyDetails")
    public ResponseEntity getUserByPhoneNumber() throws JsonProcessingException {
        try {
            log.info("UserController getMyDetails ");
            Long id = (Long) session.getAttribute("id");
            GetUserDetailsResponse response =  userService.getMyDetails(id);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get My Details",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/masterCategories")
    public ResponseEntity getMasterCategories() {
        try {
            log.info("UserController get Master Categories ...");
            Long id = (Long) session.getAttribute("id");
            return ResponseEntity.ok(BaseResponse.builder().data(CATEGORY_MAP).build());
        } catch (Exception e) {
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Get User master categories",
                    e,
                    "production-server-1",
                    "Production",
                    "UserController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @GetMapping("/createUserQrMap")
    public ResponseEntity createQrMap() {
        try {
            log.info("UserController create User Qr Map ...");
            Long id = (Long) session.getAttribute("id");
            userService.createUserQrMapping();
            return ResponseEntity.ok(BaseResponse.builder().data(null).build());
        } catch (Exception e) {
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "User Create User QR Map",
                    e,
                    "production-server-1",
                    "Production",
                    "UserController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @GetMapping("/createUserQrMapImage")
    public ResponseEntity createQrMapImage() {
        try {
            log.info("UserController create User Qr Map ...");
            Long id = (Long) session.getAttribute("id");
            userService.createUserQrMappingImage();
            return ResponseEntity.ok(BaseResponse.builder().data(null).build());
        } catch (Exception e) {
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @PostMapping("/createFcmToken")
    public ResponseEntity createFcmToken(@RequestBody UserTokenRequest request) {
        try {
            log.info("UserController createFcmToken email : {} ", request);
            Long id = (Long) session.getAttribute("id");
            UserFcmToken response =  userService.createUserFcmToken(request, id);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create FCM Token",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/bill-categories")
    public ResponseEntity getActiveBillCategories() {
        try {
            log.info("UserController getActiveBillCategories");
            List<BillCategoryResponse> categories = userService.getActiveBillCategories();
            return ResponseEntity.ok(BaseResponse.builder().data(categories).build());
        } catch (ApplicationException e) {
            log.error("Error fetching bill categories", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Bill Categories",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/utility-bill-attributes")
    public ResponseEntity getUtilityBillAttributes(
            @RequestParam Long billCategoryId,
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "50") int size) {
        try {
            log.info("UserController getUtilityBillAttributes for category: {}, page: {}, size: {}",
                    billCategoryId, page, size);
            Page<UtilityBillAttributeResponse> attributes = userService.getUtilityBillAttributes(billCategoryId, page, size);
            return ResponseEntity.ok(BaseResponse.builder().data(attributes).build());
        } catch (ApplicationException e) {
            log.error("Error fetching utility bill attributes", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Utility Bill Attributes",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/bonuses-by-statuses")
    public ResponseEntity getUserBonusesByStatuses(@RequestParam Long userId, 
                                                  @RequestParam List<BonusStatus> statuses,
                                                  @RequestParam(defaultValue = "0") int page,
                                                  @RequestParam(defaultValue = "20") int size) {
        try {
            log.info("UserController getUserBonusesByStatuses userId: {}, statuses: {}, page: {}, size: {}", userId, statuses, page, size);
            UserBonusResponse response = userBonusService.getUserBonusesByStatusesWithSum(userId, statuses, page, size);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (Exception e) {
            log.error("Error in getUserBonusesByStatuses", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "User get bonuses by statuses",
                    e,
                    "production-server-1",
                    "Production",
                    "UserController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @PostMapping("/scratchBonus/{userBonusId}")
    public ResponseEntity scratchBonus(@PathVariable Long userBonusId) {
        try {
            Long userId = (Long) session.getAttribute("id");
            log.info("UserController scratchBonus userBonusId: {} by userId: {}", userBonusId, userId);
            UserBonus scratchedBonus = userService.scratchBonus(userBonusId, userId);
            return ResponseEntity.ok(BaseResponse.builder().data(scratchedBonus).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Scratch Bonus",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/businessTypes")
    public ResponseEntity getAllBusinessTypes() {
        try {
            log.info("UserController getAllBusinessTypes request");
            
            List<BusinessTypeWithKycResponse> businessTypes = businessTypeService.getAllBusinessTypesWithKyc();
            
            return ResponseEntity.ok(BaseResponse.builder().data(businessTypes).build());
            
        } catch (Exception e) {
            log.error("Error fetching business types with KYC masters", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "User get business types",
                    e,
                    "production-server-1",
                    "Production",
                    "UserController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    @PostMapping("/kyc-details")
    public ResponseEntity createUserKycDetails(
            @RequestParam Long businessTypeId,
            @RequestParam Long businessKycMasterId,
            @RequestParam String businessKycIdentifier,
            @RequestParam(required = false) MultipartFile file,
            @RequestParam(required = false) String text) {
        try {
            log.info("UserController createUserKycDetails for businessTypeId: {}, businessKycMasterId: {}, businessKycIdentifier: {}", 
                    businessTypeId, businessKycMasterId, businessKycIdentifier);
            
            Long userId = (Long) session.getAttribute("id");
            
            UserKycDetailsRequest request = UserKycDetailsRequest.builder()
                    .businessTypeId(businessTypeId)
                    .businessKycMasterId(businessKycMasterId)
                    .businessKycIdentifier(businessKycIdentifier)
                    .text(text)
                    .build();
            
            UserKycDetails kycDetails = userKycDetailsService.createOrUpdateUserKycDetails(userId, request, file);
            
            return ResponseEntity.ok(BaseResponse.builder().data(kycDetails).build());
            
        } catch (ApplicationException e) {
            log.error("Error creating user KYC details", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create KYC Details",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Unexpected error creating user KYC details", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Create KYC Details",
                e,
                "production-server-1",
                "Production",
                "UserController"
            );
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

}
