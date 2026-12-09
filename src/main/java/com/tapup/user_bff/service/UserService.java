package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.google.zxing.BarcodeFormat;
import com.google.zxing.WriterException;
import com.google.zxing.client.j2se.MatrixToImageWriter;
import com.google.zxing.common.BitMatrix;
import com.google.zxing.qrcode.QRCodeWriter;
import com.tapup.user_bff.app_enum.BonusStatus;
import com.tapup.user_bff.app_enum.LoanStatus;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.request.PartialKycUpdateRequest;
import com.tapup.user_bff.dto.request.user.MapUserQrRequest;
import com.tapup.user_bff.dto.request.user.UpdateUserDetailsRequest;
import com.tapup.user_bff.dto.request.user.UserTokenRequest;
import com.tapup.user_bff.dto.response.BillCategoryResponse;
import com.tapup.user_bff.dto.response.GetUserDetailsResponse;
import com.tapup.user_bff.dto.response.PartialKycUpdateResponse;
import com.tapup.user_bff.dto.response.UserKycDetailsResponse;
import com.tapup.user_bff.dto.response.UtilityBillAttributeResponse;
import com.tapup.user_bff.dto.society.SocietyDetailsDto;
import com.tapup.user_bff.dto.society.SocietyFlatsDto;
import com.tapup.user_bff.dto.user.SupplierQRDTO;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.dto.user.UserSettingsDto;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.model.dto.DiscountDescription;
import com.tapup.user_bff.model.dto.MembershipConfig;
import com.tapup.user_bff.model.dto.UserData;
import com.tapup.user_bff.model.program.UserBonus;
import com.tapup.user_bff.repository.NachRepository;
import com.tapup.user_bff.repository.UserFcmTokenRepository;
import com.tapup.user_bff.repository.UserQrMappingRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.repository.BillCategoryRepository;
import com.tapup.user_bff.repository.UtilityBillAttributeRepository;
import com.tapup.user_bff.repository.UserBonusRepository;
import com.tapup.user_bff.repository.UserSettingsRepository;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.security.dto.RegistrationRequest;
import com.tapup.user_bff.security.security_enum.UserRole;
import com.tapup.user_bff.utils.EmailService;
import com.tapup.user_bff.utils.GeneralMessageAccessor;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.RandomStringUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.thymeleaf.context.Context;
import org.thymeleaf.spring6.SpringTemplateEngine;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.*;
import java.util.stream.Collectors;

import static com.tapup.user_bff.constants.ApplicationConstant.*;

@Slf4j
@Service
public class UserService {

    private static final String REGISTRATION_SUCCESSFUL = "registration_successful";
    private static final String EMAIL_ALREADY_EXISTS = "email_already_exists";
    private static final String USERNAME_ALREADY_EXISTS = "username_already_exists";
    private static final String USERNAME_OR_PASSWORD_INVALID = "Invalid username or password.";

    private final UserRepository userRepository;
    private final UserFcmTokenRepository userFcmTokenRepository;
    private final BillCategoryRepository billCategoryRepository;
    private final UtilityBillAttributeRepository utilityBillAttributeRepository;
    private final UserBonusRepository userBonusRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final NachRepository nachRepository;
    private final LoansRepository loansRepository;
    private final UserKycDetailsService userKycDetailsService;

    private final BCryptPasswordEncoder bCryptPasswordEncoder;


    private final GeneralMessageAccessor generalMessageAccessor;

    @Autowired
    private HttpSession session;

    private final UserQrMappingRepository userQrMappingRepository;

    private final SocietyService societyService;

    private final EmailService emailService;

    @Autowired
    private SpringTemplateEngine templateEngine;

    @Value("${enable.partner}")
    private String enabledPartner;

    @Autowired
    public UserService(UserRepository userRepository, BCryptPasswordEncoder bCryptPasswordEncoder,
                       GeneralMessageAccessor generalMessageAccessor, UserQrMappingRepository userQrMappingRepository,
                       UserFcmTokenRepository userFcmTokenRepository, SocietyService societyService,
                       BillCategoryRepository billCategoryRepository, UtilityBillAttributeRepository utilityBillAttributeRepository,
                       UserBonusRepository userBonusRepository, UserSettingsRepository userSettingsRepository, 
                       NachRepository nachRepository, LoansRepository loansRepository, EmailService emailService,
                       UserKycDetailsService userKycDetailsService) {
        this.userRepository = userRepository;
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
        this.generalMessageAccessor = generalMessageAccessor;
        this.userQrMappingRepository = userQrMappingRepository;
        this.userFcmTokenRepository = userFcmTokenRepository;
        this.societyService = societyService;
        this.billCategoryRepository = billCategoryRepository;
        this.utilityBillAttributeRepository = utilityBillAttributeRepository;
        this.userBonusRepository = userBonusRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.nachRepository = nachRepository;
        this.loansRepository = loansRepository;
        this.emailService = emailService;
        this.userKycDetailsService = userKycDetailsService;
    }

    public User findByUsernameAndIsActiveTrue(String username) {

        return userRepository.findByUserNameAndIsActiveTrue(username);
    }

//    public RegistrationResponse registration(RegistrationRequest registrationRequest) throws ApplicationException {
//
//        validateUser(registrationRequest);
//
//        final User user = UserMapper.INSTANCE.convertToUser(registrationRequest);
//        user.setPassword(bCryptPasswordEncoder.encode(user.getPassword()));
//
//        if(registrationRequest.getUserType().equalsIgnoreCase("admin"))
//            user.setUserRole(UserRole.ADMIN);
//        else if(registrationRequest.getUserType().equalsIgnoreCase("merchant"))
//            user.setUserRole(UserRole.MERCHANT);
//        else
//            user.setUserRole(UserRole.USER);
//
//        user.setCreatedAt(new Date());
//        user.setUpdatedAt(new Date());
//
//        userRepository.save(user);
//
//        final String username = registrationRequest.getFirstName();
//        //final String registrationSuccessMessage = generalMessageAccessor.getMessage(null, REGISTRATION_SUCCESSFUL, username);
//
//        log.info("{} registered successfully!", username);
//
//        return new RegistrationResponse("Registration Successful..");
//    }


//    @Override
//    public UserGetAllResponse getAllUsers(Pageable pageable) {
//        UserGetAllResponse res = new UserGetAllResponse();
//        List<UserDto> userDtoList = new ArrayList<>();
//        Page<User> users =  userRepository.findAll(pageable);
//        if(!CollectionUtils.isEmpty(users.getContent())) {
//            for(User user : users.getContent()) {
//                UserDto dto = UserDto.builder()
//                        .id(user.getId())
//                        .email(user.getEmail())
//                        .name(user.getName())
//                        .userRole(user.getUserRole())
//                        .username(user.getUsername())
//                        .build();
//
//                userDtoList.add(dto);
//            }
//        }
//
//        return UserGetAllResponse.builder()
//                .data(userDtoList)
//                .totalElements(users.getTotalElements())
//                .totalPages(users.getTotalPages())
//                .build();
//    }

    public String removeUserById(Long id) {
        userRepository.deleteById(id);
        return "Removed Successfully";
    }

    public void validateUser(RegistrationRequest registrationRequest) throws ApplicationException {

        final String email = registrationRequest.getEmail();
        final String username = registrationRequest.getFirstName();

        checkEmail(email);
        //checkUsername(username);
    }

//    private void checkUsername(String username) throws ApplicationException {
//
//        final boolean existsByUsername = userRepository.existsByUserName(username);
//
//        if (existsByUsername) {
//
//            log.warn("{} is already being used!", username);
//
//            //final String existsUsername = exceptionMessageAccessor.getMessage(null, USERNAME_ALREADY_EXISTS);
//            throw new ApplicationException(USERNAME_ALREADY_EXISTS);
//        }
//
//    }

    private void checkEmail(String email) throws ApplicationException {

        final boolean existsByEmail = userRepository.existsByEmail(email);

        if (existsByEmail) {

            log.warn("{} is already being used!", email);

            //final String existsEmail = exceptionMessageAccessor.getMessage(null, EMAIL_ALREADY_EXISTS);
            throw new ApplicationException(EMAIL_ALREADY_EXISTS);
        }
    }


    public User findByPhoneNumber(String phoneNumber) {
        Optional<User> optionalUser = userRepository.findByPhoneNumberAndIsActiveTrue(phoneNumber);
        return optionalUser.orElse(null);
    }

    public User findByPhoneNumberBySupplier(Long loggedInUserId, String phoneNumber) {
        Optional<User> optionalUser = userRepository.findByPhoneNumberAndIsActiveTrue(phoneNumber);
        return optionalUser.orElse(null);
    }

    public Optional<User> findByEmail(String email) {
        return userRepository.findByEmailAndIsActiveTrue(email);
    }

    public User findById(Long id) {
        Optional<User> optionalUser = userRepository.findById(id);
        return optionalUser.orElse(null);
    }

    public List<User> findByOwnerId(Long ownerId) {
        return userRepository.findByOwnerId(ownerId);
    }

    public List<User> findByIsOwnerTrue() {
        return userRepository.findByIsOwnerTrue();
    }

    public User saveUser(User user) {
        return userRepository.save(user);
    }

    public User createUser(String phoneNumber, String firstName, String lastName) {
        User user = User.builder()
                .phoneNumber(phoneNumber)
                .userName(phoneNumber)
                .firstName(firstName)
                .lastName(lastName)
                .userRole(UserRole.USER)
                .isActive(true)
                .build();

        UserData userData = new UserData();

        Map<String, Integer> installmentConfig = new HashMap<>();
        installmentConfig.put("7 days", 7);
        installmentConfig.put("15 days", 15);
        installmentConfig.put("21 days", 21);
        installmentConfig.put("30 days", 30);
        installmentConfig.put("45 days", 45);
        installmentConfig.put("60 days", 60);
        installmentConfig.put("4 weeks", 4);
        userData.setInstallmentConfig(installmentConfig);

        Map<String,Double> recurringConfig = new HashMap<>();
        recurringConfig.put("Monthly", 0D);
        recurringConfig.put("3 Months", 0D);
        recurringConfig.put("6 Months", 0D);
        recurringConfig.put("Yearly", 0D);
        userData.setRecurringConfig(recurringConfig);

        List<MembershipConfig> membershipConfigs = new ArrayList<>();
        MembershipConfig daily = MembershipConfig.builder().code("daily").name("Daily").suffix("day").value(500D).order(1).build();
        MembershipConfig weekly = MembershipConfig.builder().code("weekly").name("Weekly").suffix("week").value(1500D).order(2).build();
        MembershipConfig monthly = MembershipConfig.builder().code("monthly").name("Monthly").suffix("month").value(3000D).order(3).build();
        MembershipConfig quarterly = MembershipConfig.builder().code("quarterly").name("Quarterly").suffix("3 months").value(6000D).order(4).build();
        MembershipConfig halfYearly = MembershipConfig.builder().code("halfYearly").name("Half-Yearly").suffix("6 months").value(12000D).order(5).build();
        MembershipConfig yearly = MembershipConfig.builder().code("yearly").name("Yearly").suffix("12 months").value(20000D).order(6).build();

        membershipConfigs.add(daily);
        membershipConfigs.add(weekly);
        membershipConfigs.add(monthly);
        membershipConfigs.add(quarterly);
        membershipConfigs.add(halfYearly);
        membershipConfigs.add(yearly);

        userData.setMembershipConfigs(membershipConfigs);

        ObjectMapper objectMapper = new ObjectMapper();
        String data = "";
        try {
            data = objectMapper.writeValueAsString(userData);
        } catch (JsonProcessingException e) {
            log.error("Error in setting user data : ", e);
        }
        user.setData(data);

        return saveUser(user);
    }

    public PartialKycUpdateResponse updatePartialKyc(PartialKycUpdateRequest request, Long id) throws ApplicationException {

        Optional<User> optionalUser = userRepository.findById(id);
        if(optionalUser.isEmpty())
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);
        User user = optionalUser.get();

        if(!StringUtils.isEmpty(request.getFirstName()))
            user.setFirstName(request.getFirstName());

        if(!StringUtils.isEmpty(request.getLastName()))
            user.setLastName(request.getLastName());

        if(!StringUtils.isEmpty(request.getEmail()))
            user.setEmail(request.getEmail());

        if(request.getIsBusiness() != null) {
            user.setIsBusiness(request.getIsBusiness());
            if (!StringUtils.isEmpty(request.getCategory()) && CATEGORY_MAP.get(request.getCategory()) != null)
                user.setCategory(request.getCategory());
        }

        if(!StringUtils.isEmpty(request.getBusinessName()))
            user.setBusinessName(request.getBusinessName());
        
        user = userRepository.save(user);

        // Send KYC update notification email to ops@example.com
        try {
            Map<String, Object> templateModel = new HashMap<>();
            templateModel.put("firstName", user.getFirstName());
            templateModel.put("lastName", user.getLastName());
            templateModel.put("email", user.getEmail());
            templateModel.put("businessName", user.getBusinessName());
            templateModel.put("userId", user.getId());
            templateModel.put("phoneNumber", user.getPhoneNumber());
            templateModel.put("updateTime", java.time.LocalDateTime.now().format(java.time.format.DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss")));
            
            emailService.sendEmailWithTemplate(
                "admin@example.com",
                "KYC Update Notification - User ID: " + user.getId(),
                "kyc-update-notification",
                templateModel,
                "ops@example.com",
                    null
            );
            
            log.info("KYC update notification email sent successfully for user ID: {}", user.getId());
        } catch (Exception e) {
            log.error("Failed to send KYC update notification email for user ID: {}", user.getId(), e);
        }

        UserDto userDto = mapUserToUserDto(user);
        return PartialKycUpdateResponse.builder()
                .userDto(userDto)
                .build();
    }


    public User createUserForOwner(String phoneNumber, String firstName, String lastName, String email, UserRole role, Long ownerId, String businessName) {
        User user = User.builder()
                .phoneNumber(phoneNumber)
                .userName(phoneNumber)
                .firstName(firstName)
                .lastName(lastName)
                .userRole(role)
                .ownerId(ownerId)
                .businessName(businessName)
                .isBusiness(Boolean.TRUE)
                .isActive(true)
                .build();

        UserData userData = new UserData();

        Map<String, Integer> installmentConfig = new HashMap<>();
        installmentConfig.put("7 days", 7);
        installmentConfig.put("15 days", 15);
        installmentConfig.put("21 days", 21);
        installmentConfig.put("30 days", 30);
        installmentConfig.put("45 days", 45);
        installmentConfig.put("60 days", 60);
        installmentConfig.put("4 weeks", 4);
        userData.setInstallmentConfig(installmentConfig);

        Map<String,Double> recurringConfig = new HashMap<>();
        recurringConfig.put("Monthly", 0D);
        recurringConfig.put("3 Months", 0D);
        recurringConfig.put("6 Months", 0D);
        recurringConfig.put("Yearly", 0D);
        userData.setRecurringConfig(recurringConfig);

        List<MembershipConfig> membershipConfigs = new ArrayList<>();
        MembershipConfig daily = MembershipConfig.builder().code("daily").name("Daily").suffix("day").value(500D).order(1).build();
        MembershipConfig weekly = MembershipConfig.builder().code("weekly").name("Weekly").suffix("week").value(1500D).order(2).build();
        MembershipConfig monthly = MembershipConfig.builder().code("monthly").name("Monthly").suffix("month").value(3000D).order(3).build();
        MembershipConfig quarterly = MembershipConfig.builder().code("quarterly").name("Quarterly").suffix("3 months").value(6000D).order(4).build();
        MembershipConfig halfYearly = MembershipConfig.builder().code("halfYearly").name("Half-Yearly").suffix("6 months").value(12000D).order(5).build();
        MembershipConfig yearly = MembershipConfig.builder().code("yearly").name("Yearly").suffix("12 months").value(20000D).order(6).build();

        membershipConfigs.add(daily);
        membershipConfigs.add(weekly);
        membershipConfigs.add(monthly);
        membershipConfigs.add(quarterly);
        membershipConfigs.add(halfYearly);
        membershipConfigs.add(yearly);

        userData.setMembershipConfigs(membershipConfigs);

        ObjectMapper objectMapper = new ObjectMapper();
        String data = "";
        try {
            data = objectMapper.writeValueAsString(userData);
        } catch (JsonProcessingException e) {
            log.error("Error in setting user data : ", e);
        }
        user.setData(data);

        return saveUser(user);
    }

    public UserFcmToken createUserFcmToken(UserTokenRequest request, Long userId) throws ApplicationException {

        if(StringUtils.isEmpty(request.getDeviceId()))
            throw new ApplicationException("Device Id cannot be empty", HttpStatus.BAD_REQUEST);

        if(StringUtils.isEmpty(request.getToken()))
            throw new ApplicationException("Token cannot be empty", HttpStatus.BAD_REQUEST);

        Optional<UserFcmToken> optionalUserFcmToken = userFcmTokenRepository.findByDeviceId(request.getDeviceId());
        UserFcmToken userFcmToken = null;
        if(optionalUserFcmToken.isPresent()) {
            userFcmToken = optionalUserFcmToken.get();
            userFcmToken.setToken(request.getToken());
            userFcmToken.setUserId(userId);
        }
        else
            userFcmToken = UserFcmToken.builder()
                    .userId(userId)
                    .token(request.getToken())
                    .deviceId(request.getDeviceId())
                    .build();
        return userFcmTokenRepository.save(userFcmToken);

    }

    public GetUserDetailsResponse getUserDetailsResponse(User user, UserQrMapping qrMapping, Loans loan) throws JsonProcessingException, ApplicationException {
        if(user == null)
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);

        ObjectMapper objectMapper = new ObjectMapper();

        UserDto userDto = mapUserToUserDto(user);

        if(loan != null)
            userDto.setBusinessName(loan.getBorrowerBusinessName());
        else

        if(StringUtils.isEmpty(user.getCategory()))
            userDto.setIsPostPaid(Boolean.TRUE);
        else {
            if(CATEGORY_MAP.get(user.getCategory()) == null)
                userDto.setIsPostPaid(Boolean.TRUE);
            else if(CATEGORY_MAP.get(user.getCategory()).equals("post-paid"))
                userDto.setIsPostPaid(Boolean.TRUE);
            else if(CATEGORY_MAP.get(user.getCategory()).equals("pre-paid"))
                userDto.setIsPostPaid(Boolean.FALSE);
        }

        String data = "";

        // Deprecated, to be removed
        Map<String, Integer> installmentConfig = new HashMap<>();

        if(StringUtils.isEmpty(user.getData())) {

            UserData userData = new UserData();

            installmentConfig.put("7 days", 7);
            installmentConfig.put("15 days", 15);
            installmentConfig.put("21 days", 21);
            installmentConfig.put("30 days", 30);
            installmentConfig.put("45 days", 45);
            installmentConfig.put("60 days", 60);
            installmentConfig.put("4 weeks", 4);
            userData.setInstallmentConfig(installmentConfig);

            Map<String, Double> recurringConfig = new HashMap<>();
            recurringConfig.put("Monthly", 0D);
            recurringConfig.put("3 Months", 0D);
            recurringConfig.put("6 Months", 0D);
            recurringConfig.put("Yearly", 0D);
            userData.setRecurringConfig(recurringConfig);

            List<MembershipConfig> membershipConfigs = new ArrayList<>();
            MembershipConfig daily = MembershipConfig.builder().code("daily").name("Daily").suffix("day").value(500D).order(1).build();
            MembershipConfig weekly = MembershipConfig.builder().code("weekly").name("Weekly").suffix("week").value(1500D).order(2).build();
            MembershipConfig monthly = MembershipConfig.builder().code("monthly").name("Monthly").suffix("month").value(3000D).order(3).build();
            MembershipConfig quarterly = MembershipConfig.builder().code("quarterly").name("Quarterly").suffix("3 months").value(6000D).order(4).build();
            MembershipConfig halfYearly = MembershipConfig.builder().code("halfYearly").name("Half-Yearly").suffix("6 months").value(12000D).order(5).build();
            MembershipConfig yearly = MembershipConfig.builder().code("yearly").name("Yearly").suffix("12 months").value(20000D).order(6).build();

            membershipConfigs.add(daily);
            membershipConfigs.add(weekly);
            membershipConfigs.add(monthly);
            membershipConfigs.add(quarterly);
            membershipConfigs.add(halfYearly);
            membershipConfigs.add(yearly);

            userData.setMembershipConfigs(membershipConfigs);

            Map<String, Double> discountConfig = new HashMap<>();
            discountConfig.put("Welcome", 0D);

            try {
                data = objectMapper.writeValueAsString(userData);
            } catch (JsonProcessingException e) {
                log.error("Error in setting user data : ", e);
            }
        } else {
            data = user.getData();
        }

        UserData userDataRes;
        if(StringUtils.isEmpty(user.getData())) {
            user.setData(data);

            userRepository.save(user);
            userDataRes = objectMapper.readValue(data, UserData.class);
        } else {
            userDataRes = objectMapper.readValue(user.getData(), UserData.class);
        }

        userDto.setUserData(userDataRes);

        List<MembershipConfig> membershipConfigs = userDto.getUserData().getMembershipConfigs();


        MembershipConfig minConfig = membershipConfigs.stream()
                .filter(config -> config.getValue() > 0)
                .min(Comparator.comparingDouble(MembershipConfig::getValue))
                .orElse(null);

        if (minConfig != null) {

            double minValue = minConfig.getValue();
            String minValueCode = minConfig.getCode();

            membershipConfigs = membershipConfigs.stream()
                    .map(config -> {
                        // Skip zero values
                        if (config.getValue() == 0) {
                            config.setDiscount(0);
                            return config;
                        }

                        // Calculate equivalent value based on the minValue's duration
                        double equivalentValue = (minValue * DURATION_MAP.get(config.getCode())) / DURATION_MAP.get(minValueCode);
                        double discount = (1 - (config.getValue() / equivalentValue)) * 100;
                        int discountCeiled = (int) Math.ceil(discount);

                        config.setDiscount(discountCeiled);
                        return config;
                    })
                    .toList();

        }

        Map<String, Double> membershipMap = new HashMap<>();
        for(MembershipConfig obj : membershipConfigs) {
            List<DiscountDescription> filteredDiscountList = new ArrayList<>();
            membershipMap.put(obj.getCode(), obj.getValue());

            if(!CollectionUtils.isEmpty(obj.getDiscountDescriptionList())) {
                for (DiscountDescription discountDescription : obj.getDiscountDescriptionList()) {
                    if (!StringUtils.isEmpty(discountDescription.getName())
                            && !discountDescription.getName().equalsIgnoreCase("null")) {
                        filteredDiscountList.add(discountDescription);
                    }
                }
            }
            obj.setDiscountDescriptionList(filteredDiscountList);
        }

        List<SocietyFlatsDto> societyFlatsDtos = new ArrayList<>();
        SocietyDetailsDto societyDetailsDto = null;
        if(StringUtils.isNotEmpty(user.getCategory()) && user.getCategory().equalsIgnoreCase(SOCIETY_CATEGORY)) {
            //if(qrMapping != null && qrMapping.getSocietyId() != null)   To map society at qr level if admin as multiple societies
            societyFlatsDtos = societyService.getSocietyFlatsDto(user.getId());
            societyDetailsDto = societyService.getSocietyDetailsByAdminId(user.getId());
        }

        // Check if user has active Nach
        Boolean isNachActive = false;
        try {
            Optional<Nach> activeNach = nachRepository.findByUserIdAndStatus(user.getId(), LoanStatus.ACTIVE.name());
            isNachActive = activeNach.isPresent();
            log.debug("Nach active status for user {}: {}", user.getId(), isNachActive);
        } catch (Exception e) {
            log.error("Error checking Nach active status for user {}: {}", user.getId(), e.getMessage());
            // Default to false if there's an error checking Nach status
            isNachActive = false;
        }

        // Check if user has UserSettings, create DTO with defaults if not found
        UserSettingsDto userSettingsDto;
        try {
            // Determine target userId based on logged-in user's isOwner status
            Long targetUserId;
            if (user.getIsOwner() != null && user.getIsOwner()) {
                // Logged-in user is owner, use their ID as targetUserId
                targetUserId = user.getId();
            } else {
                // Logged-in user is not owner, use their ownerId
                targetUserId = user.getOwnerId();
                if (targetUserId == null) {
                    throw new ApplicationException("Cannot determine target user for settings", HttpStatus.BAD_REQUEST);
                }
            }

            Optional<UserSettings> userSettingsOptional = userSettingsRepository.findByUserId(targetUserId);
            if (userSettingsOptional.isPresent()) {
                UserSettings userSettings = userSettingsOptional.get();
                userSettingsDto = UserSettingsDto.builder()
                    .id(userSettings.getId())
                    .newCustomerRequireApproval(userSettings.getNewCustomerRequireApproval())
                    .alwaysRequireApproval(userSettings.getAlwaysRequireApproval())
                    .autoApproval(userSettings.getAutoApproval())
                    .firstPaymentNotification(userSettings.getFirstPaymentNotification())
                    .build();
            } else {
                // Create DTO with default values if UserSettings doesn't exist
                userSettingsDto = UserSettingsDto.builder()
                    .newCustomerRequireApproval(false)
                    .alwaysRequireApproval(false)
                    .autoApproval(true)
                    .firstPaymentNotification(false)
                    .build();
            }
        } catch (Exception e) {
            log.error("Error retrieving UserSettings for user {}: {}", user.getId(), e.getMessage());
            // Create DTO with default values if there's an error
            userSettingsDto = UserSettingsDto.builder()
                .newCustomerRequireApproval(false)
                .alwaysRequireApproval(false)
                .autoApproval(true)
                .firstPaymentNotification(false)
                .build();
        }

        // Get user KYC details with signed URLs
        List<UserKycDetailsResponse> userKycDetails = new ArrayList<>();
        try {
            userKycDetails = userKycDetailsService.getUserKycDetailsWithSignedUrls(user.getId());
            log.debug("Retrieved {} KYC details for user {}", userKycDetails.size(), user.getId());
        } catch (Exception e) {
            log.error("Error retrieving KYC details for user {}: {}", user.getId(), e.getMessage());
            // Continue with empty list if there's an error
        }

        return GetUserDetailsResponse.builder()
                .userDto(userDto)
                .installmentConfig(installmentConfig)
                .membershipMap(membershipMap)
                .flatsDtos(societyFlatsDtos)
                .societyDetailsDto(societyDetailsDto)
                .partner(enabledPartner)
                .isNachActive(isNachActive)
                .userSettingsDto(userSettingsDto)
                .userKycDetails(userKycDetails)
                .build();
    }

    public GetUserDetailsResponse getUserDetails(String phoneNumber, Long loggedInUserId) throws ApplicationException, JsonProcessingException {
        User user = findByPhoneNumber(phoneNumber);

        if(user == null)
            return GetUserDetailsResponse.builder().build();

        Long borrwerid = user.getId();

        List<Long> allUserIds = new ArrayList<>();
        allUserIds.add(loggedInUserId);
        User lender = findById(loggedInUserId);
        if(lender.getIsOwner() != null && lender.getIsOwner().equals(Boolean.TRUE)) {
            List<User> childUsers = findByOwnerId(lender.getId());
            if (!childUsers.isEmpty()) {
                childUsers.forEach(childUser -> allUserIds.add(childUser.getId()));
            }
        } else if(lender.getOwnerId() != null) {
            allUserIds.add(lender.getOwnerId());
            List<User> childUsers = findByOwnerId(lender.getOwnerId());
            if (!childUsers.isEmpty()) {
                childUsers.forEach(childUser -> {
                    if (!childUser.getId().equals(loggedInUserId)) {
                        allUserIds.add(childUser.getId());
                    }
                });
            }
        }

        // Fetch latest loan between borrower and all user IDs as lenders
        Loans latestLoan = null;
        if (!allUserIds.isEmpty()) {
            Pageable pageable = PageRequest.of(0, 1);
            Page<Loans> loansPage = loansRepository.findLatestLoanByBorrowerAndLenders(borrwerid, allUserIds, pageable);
            if (loansPage.hasContent()) {
                latestLoan = loansPage.getContent().get(0);

            }
        }

        return getUserDetailsResponse(user, null , latestLoan);
    }


    public GetUserDetailsResponse getUserCoreDetails(String phoneNumber) throws ApplicationException, JsonProcessingException {
        User user = findByPhoneNumber(phoneNumber);

        if(user == null)
            return GetUserDetailsResponse.builder().build();

        return getUserDetailsResponse(user, null , null);
    }

    public GetUserDetailsResponse getMyDetails(Long id) throws ApplicationException, JsonProcessingException {
        User user = findById(id);
        GetUserDetailsResponse response = getUserDetailsResponse(user, null, null);

        User ownerUser = null;
        if(user.getOwnerId() != null) {
            ownerUser = findById(user.getOwnerId());
        }

        response.getUserDto().setBlockSearchByPhone(Objects.requireNonNullElse(ownerUser, user).getBlockSearchByPhone());
        response.getUserDto().setMandatoryRemarks(Objects.requireNonNullElse(ownerUser, user).getMandatoryRemarks());

        return response;
    }

    public GetUserDetailsResponse getUserDetailsByReference(String reference) throws ApplicationException, JsonProcessingException {

        Optional<UserQrMapping> userQrMappingOptional = userQrMappingRepository.findByReference(reference);
        if(userQrMappingOptional.isEmpty())
            throw new ApplicationException("User mapping not found", HttpStatus.BAD_REQUEST);

        UserQrMapping userQrMapping = userQrMappingOptional.get();

        if(userQrMapping.getUserId() == null || userQrMapping.getIsActive() != Boolean.TRUE )
            throw new ApplicationException("User mapping not found", HttpStatus.BAD_REQUEST);

        Optional<User> optionalUser = userRepository.findById(userQrMapping.getUserId());

        if(optionalUser.isEmpty())
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);
        User user = findById(optionalUser.get().getId());
        return getUserDetailsResponse(user, userQrMappingOptional.get(), null);
    }

    public User getBasicUserByQRReference(String reference) throws ApplicationException, JsonProcessingException {

        Optional<UserQrMapping> userQrMappingOptional = userQrMappingRepository.findByReference(reference);

        if(userQrMappingOptional.isEmpty())
            throw new ApplicationException("User mapping not found", HttpStatus.BAD_REQUEST);

        UserQrMapping userQrMapping = userQrMappingOptional.get();

        if(userQrMapping.getUserId() == null || userQrMapping.getIsActive() != Boolean.TRUE )
            throw new ApplicationException("User mapping not found", HttpStatus.BAD_REQUEST);

        Optional<User> optionalUser = userRepository.findById(userQrMapping.getUserId());

        if(optionalUser.isEmpty())
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);

        return optionalUser.get();
    }


    public GetUserDetailsResponse updateUserDetailsByPhoneNumber(UpdateUserDetailsRequest request) throws ApplicationException, JsonProcessingException {

        Optional<User> optionalUser = userRepository.findByPhoneNumberAndIsActiveTrue(request.getPhoneNumber());

        if(optionalUser.isEmpty())
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);


        User user = findById(optionalUser.get().getId());

        if(!StringUtils.isEmpty(request.getPan()) && !request.getPan().equalsIgnoreCase("null") )
            user.setPan(request.getPan());

        if(!StringUtils.isEmpty(request.getAadhar()) && !request.getAadhar().equalsIgnoreCase("null") )
            user.setAadhar(request.getAadhar());

        if(!StringUtils.isEmpty(request.getAddress()) && !request.getAddress().equalsIgnoreCase("null") )
            user.setAddress(request.getAddress());

        if(!StringUtils.isEmpty(request.getBusinessName()) && !request.getBusinessName().equalsIgnoreCase("null") )
            user.setBusinessName(request.getBusinessName());

        if(!StringUtils.isEmpty(request.getBeneficiaryAccountNumber()) && !request.getBeneficiaryAccountNumber().equalsIgnoreCase("null") )
            user.setBeneficiaryAccountNumber(request.getBeneficiaryAccountNumber());

        if(!StringUtils.isEmpty(request.getBeneficiaryAccountName()) && !request.getBeneficiaryAccountName().equalsIgnoreCase("null") )
            user.setBeneficiaryAccountName(request.getBeneficiaryAccountName());

        if(!StringUtils.isEmpty(request.getBeneficiaryIfscCode()) && !request.getBeneficiaryIfscCode().equalsIgnoreCase("null") )
            user.setBeneficiaryIfscCode(request.getBeneficiaryIfscCode());

        if(request.getIsBusiness() != null)
            user.setIsBusiness(request.getIsBusiness());

        ObjectMapper objectMapper = new ObjectMapper();

        UserData userDataRes = objectMapper.readValue(user.getData(), UserData.class);


        for(MembershipConfig obj : userDataRes.getMembershipConfigs()) {


            List<DiscountDescription> discountDescriptionList = new ArrayList<>();
            Double val = request.getMembershipMap().get(obj.getCode());
            if(val == null || val <= 0D)
                obj.setValue(0D);
            else
                obj.setValue(request.getMembershipMap().get(obj.getCode()));

            if(obj.getCode().equals(DAILY_SUBSCRIPTION_CODE)) {

                if(StringUtils.isEmpty(request.getDailyDiscountDescription().get("name")))
                    continue;

                DiscountDescription discountDescription = DiscountDescription.builder()
                        .name(request.getDailyDiscountDescription().get("name"))
                        .header(request.getDailyDiscountDescription().get("header"))
                        .parentDescription(request.getDailyDiscountDescription().get("parentDescription"))
                        .childDescription(request.getDailyDiscountDescription().get("childDescription"))
                        .installmentDiscount(request.getDailyDiscountMap())
                        .build();
                discountDescriptionList.add(discountDescription);

            }
            else if(obj.getCode().equals(WEEKLY_SUBSCRIPTION_CODE)) {

                if(StringUtils.isEmpty(request.getWeeklyDiscountDescription().get("name")))
                    continue;

                DiscountDescription discountDescription = DiscountDescription.builder()
                        .name(request.getWeeklyDiscountDescription().get("name"))
                        .header(request.getWeeklyDiscountDescription().get("header"))
                        .parentDescription(request.getWeeklyDiscountDescription().get("parentDescription"))
                        .childDescription(request.getWeeklyDiscountDescription().get("childDescription"))
                        .installmentDiscount(request.getWeeklyDiscountMap())
                        .build();
                discountDescriptionList.add(discountDescription);

            }
            else if(obj.getCode().equals(MONTHLY_SUBSCRIPTION_CODE)) {

                if(StringUtils.isEmpty(request.getMonthlyDiscountDescription().get("name")))
                    continue;

                DiscountDescription discountDescription = DiscountDescription.builder()
                        .name(request.getMonthlyDiscountDescription().get("name"))
                        .header(request.getMonthlyDiscountDescription().get("header"))
                        .parentDescription(request.getMonthlyDiscountDescription().get("parentDescription"))
                        .childDescription(request.getMonthlyDiscountDescription().get("childDescription"))
                        .installmentDiscount(request.getMonthlyDiscountMap())
                        .build();
                discountDescriptionList.add(discountDescription);
            }
            else if(obj.getCode().equals(QUARTERLY_SUBSCRIPTION_CODE)) {

                if(StringUtils.isEmpty(request.getQuarterlyDiscountDescription().get("name")))
                    continue;

                DiscountDescription discountDescription = DiscountDescription.builder()
                        .name(request.getQuarterlyDiscountDescription().get("name"))
                        .header(request.getQuarterlyDiscountDescription().get("header"))
                        .parentDescription(request.getQuarterlyDiscountDescription().get("parentDescription"))
                        .childDescription(request.getQuarterlyDiscountDescription().get("childDescription"))
                        .installmentDiscount(request.getQuarterlyDiscountMap())
                        .build();
                discountDescriptionList.add(discountDescription);

            }
            else if(obj.getCode().equals(HALFYEARLY_SUBSCRIPTION_CODE)) {

                if(StringUtils.isEmpty(request.getHalfYearlyDiscountDescription().get("name")))
                    continue;

                DiscountDescription discountDescription = DiscountDescription.builder()
                        .name(request.getHalfYearlyDiscountDescription().get("name"))
                        .header(request.getHalfYearlyDiscountDescription().get("header"))
                        .parentDescription(request.getHalfYearlyDiscountDescription().get("parentDescription"))
                        .childDescription(request.getHalfYearlyDiscountDescription().get("childDescription"))
                        .installmentDiscount(request.getHalfYearlyDiscountMap())
                        .build();
                discountDescriptionList.add(discountDescription);

            }
            else if(obj.getCode().equals(YEARLY_SUBSCRIPTION_CODE)) {

                if(StringUtils.isEmpty(request.getYearlyDiscountDescription().get("name")))
                    continue;

                DiscountDescription discountDescription = DiscountDescription.builder()
                        .name(request.getYearlyDiscountDescription().get("name"))
                        .header(request.getYearlyDiscountDescription().get("header"))
                        .parentDescription(request.getYearlyDiscountDescription().get("parentDescription"))
                        .childDescription(request.getYearlyDiscountDescription().get("childDescription"))
                        .installmentDiscount(request.getYearlyDiscountMap())
                        .build();
                discountDescriptionList.add(discountDescription);

            }

            obj.setDiscountDescriptionList(discountDescriptionList);
        }

        if(CATEGORY_MAP.get(request.getCategory()) == null)
            throw new ApplicationException("Wrong category sent!!!", HttpStatus.BAD_REQUEST);
        else
            user.setCategory(request.getCategory());

        String data = objectMapper.writeValueAsString(userDataRes);
        user.setData(data);

        user = userRepository.save(user);

        return getUserDetailsResponse(user, null, null);
    }

    public UserDto mapUserToUserDto(User user) {
        return UserDto.builder()
                .id(user.getId())
                .firstName(user.getFirstName())
                .lastName(user.getLastName())
                .userName(user.getUserName())
                .phoneNumber(user.getPhoneNumber())
                .email(user.getEmail())
                .pan(user.getPan())
                .aadhar(user.getAadhar())
                .userRole(user.getUserRole())
                .isBusiness(user.getIsBusiness())
                .category(user.getCategory())
                .businessName(user.getBusinessName())
                .beneficiaryAccountName(user.getBeneficiaryAccountName())
                .beneficiaryAccountNumber(user.getBeneficiaryAccountNumber())
                .beneficiaryIfscCode(user.getBeneficiaryIfscCode())
                .beneficiaryBankName(user.getBeneficiaryBankName())
                .isVerified(user.getIsVerified())
                .build();
    }

    public List<User> getUsersByUserIds(Set<Long> ids) {
        return userRepository.findByIdIn(ids);
    }

    public void createUserQrMapping() {

        log.info("mapping started : ");

        for(int i = 0; i < 1000000 ; i++) {
            try {
                if(i % 1000 == 0)
                    log.info("Creating ref counter : {} ", i);

                UserQrMapping u1 = UserQrMapping.builder()
                        .reference(RandomStringUtils.randomAlphanumeric(8).toUpperCase())
                        .build();

                userQrMappingRepository.save(u1);

            } catch (Exception ex) {
                log.error("Error creating reference");
            }
        }

    }

    public UserQrMapping mapQRwithUser(MapUserQrRequest request) throws ApplicationException {

        log.info("user with qr code mapping... : ");

        String url = request.getQrCode();
        String[] parts = url.split("=");
        String code = parts[1];

        Optional<UserQrMapping> optionalUserQrMapping = userQrMappingRepository.findByReference(code);

        Optional<User> optionalUser = userRepository.findByPhoneNumberAndIsActiveTrue(request.getPhoneNumber());

        if(optionalUserQrMapping.isEmpty())
            throw new ApplicationException("QR reference not found", HttpStatus.BAD_REQUEST);

        if(optionalUser.isEmpty())
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);

        UserQrMapping userQrMapping = optionalUserQrMapping.get();
        User user = optionalUser.get();

        if(userQrMapping.getUserId() != null)
            throw new ApplicationException("QR reference already mapped with user", HttpStatus.BAD_REQUEST);

        userQrMapping.setUserId(user.getId());
        userQrMapping.setIsActive(Boolean.TRUE);

        userQrMappingRepository.save(userQrMapping);
        return userQrMapping;
    }

    public void createUserQrMappingImage() throws WriterException, IOException {

        log.info("mapping started : ");

        Sort sort = Sort.by(Sort.Order.desc("createdAt"));
        Pageable pageable = PageRequest.of(0, 10, sort);
        Page<UserQrMapping> userQrMappings = userQrMappingRepository.findAll(pageable);

        for(UserQrMapping userQrMapping : userQrMappings.getContent()) {

            String supplierUrl = "https://circlepay.in/" + userQrMapping.getReference();

            // Create QR Code
            QRCodeWriter qrCodeWriter = new QRCodeWriter();
            BitMatrix bitMatrix = qrCodeWriter.encode(
                    supplierUrl,
                    BarcodeFormat.QR_CODE,
                    250,
                    250
            );

            // Create output directory if it doesn't exist
            Path dirPath = Paths.get("/tmp/qrcode");
            Files.createDirectories(dirPath);

            // Create output file path
            String fileName = String.format("%s.png", userQrMapping.getReference());
            Path filePath = dirPath.resolve(fileName);

            // Write QR code to file
            MatrixToImageWriter.writeToPath(
                    bitMatrix,
                    "PNG",
                    filePath
            );


            Context context = new Context();
            Map<String, Object> variables = new HashMap<>();
            variables.put("supplier", SupplierQRDTO.builder()
                    .name("TEST")
                    .referenceId(userQrMapping.getReference())
                    .qrCodeFileName("/tmp/qrcode"+fileName+".png")
                    .build());

            variables.forEach(context::setVariable);

            // Process template
//            String renderedHtml = templateEngine.process(templateName, context);
//
//            // Create output directory if it doesn't exist
//            Path dirPath = Paths.get(outputPath);
//            Files.createDirectories(dirPath);
//
//            // Create output file path
//            Path filePath = dirPath.resolve(outputFileName);
//
//            // Write the rendered HTML to file
//            Files.writeString(filePath, renderedHtml, StandardCharsets.UTF_8);


            log.info("QR Code generated successfully at: {}", filePath);

        }


        log.info("page size : {} ", userQrMappings.getContent().size());

    }

    public List<BillCategoryResponse> getActiveBillCategories() throws ApplicationException {
        List<BillCategory> categories = billCategoryRepository.findByIsActiveTrue();

        if(CollectionUtils.isEmpty(categories))
            throw new ApplicationException("No active category found", HttpStatus.BAD_REQUEST);

        return categories.stream()
                .map(category -> BillCategoryResponse.builder()
                        .id(category.getId())
                        .name(category.getName())
                        .code(category.getCode())
                        .description(category.getDescription())
                        .isActive(category.getIsActive())
                        .billerCount(category.getBillerCount())
                        .billType(category.getBillType())
                        .smallIconUrl(category.getSmallIconUrl())
                        .bannerUrl(category.getBannerUrl())
                        .build())
                .collect(Collectors.toList());
    }

    public Page<UtilityBillAttributeResponse> getUtilityBillAttributes(Long billCategoryId, int page, int size) throws ApplicationException {
        // Validate bill category exists
        if (!billCategoryRepository.existsById(billCategoryId)) {
            throw new ApplicationException("Bill category not found", HttpStatus.BAD_REQUEST);
        }

        // Create pageable with sorting
        Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.ASC, "billerName"));

        // Fetch paginated data
        Page<UtilityBillAttribute> attributes = utilityBillAttributeRepository.findByBillCategoryId(billCategoryId, pageable);

        // Map to DTO
        return attributes.map(attribute -> UtilityBillAttributeResponse.builder()
                .id(attribute.getId())
                .billCategoryId(attribute.getBillCategoryId())
                .billerName(attribute.getBillerName())
                .setuId(attribute.getSetuId())
                .setuBillerJson(attribute.getSetuBillerJson())
                .consumerParams(attribute.getConsumerParams())
                .displayOrder(attribute.getDisplayOrder())
                .build());
    }

    public UserBonus scratchBonus(Long userBonusId, Long userId) throws ApplicationException {
        Optional<UserBonus> optionalUserBonus = userBonusRepository.findById(userBonusId);
        
        if (optionalUserBonus.isEmpty()) {
            throw new ApplicationException("User bonus not found", HttpStatus.BAD_REQUEST);
        }
        
        UserBonus userBonus = optionalUserBonus.get();
        
        if (!userBonus.getUserId().equals(userId)) {
            throw new ApplicationException("Unauthorized access to user bonus", HttpStatus.FORBIDDEN);
        }

        if (!userBonus.getBonusStatus().equals(BonusStatus.ACTIVE)) {
            throw new ApplicationException("Bonus is not active, Cannot scratch right now.", HttpStatus.FORBIDDEN);
        }
        if (Boolean.TRUE.equals(userBonus.getIsScratched())) {
            throw new ApplicationException("Bonus already scratched", HttpStatus.BAD_REQUEST);
        }
        
        userBonus.setIsScratched(true);
        return userBonusRepository.save(userBonus);
    }

}