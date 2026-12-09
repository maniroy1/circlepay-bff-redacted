package com.tapup.user_bff.service;

import com.tapup.user_bff.app_enum.*;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.loan.LoanApprovalDto;
import com.tapup.user_bff.dto.request.AddUserRequest;
import com.tapup.user_bff.dto.request.LoanActionRequest;
import com.tapup.user_bff.dto.request.RemoveUserRequest;
import com.tapup.user_bff.dto.request.SendOtpRequest;
import com.tapup.user_bff.dto.request.UpsertUserSettingsRequest;
import com.tapup.user_bff.dto.request.VerifyOtpRequest;
import com.tapup.user_bff.dto.request.auth.EmailLoginOtpRequest;
import com.tapup.user_bff.dto.request.auth.VerifyEmailLoginOtpRequest;
import com.tapup.user_bff.dto.response.GetTransactionsResponse;
import com.tapup.user_bff.dto.response.SendOtpResponse;
import com.tapup.user_bff.dto.response.VerifyOtpResponse;
import com.tapup.user_bff.dto.response.auth.EmailLoginOtpResponse;
import com.tapup.user_bff.dto.transaction.TransactionDto;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.model.LoanApproval;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.OtpAction;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserAccount;
import com.tapup.user_bff.model.UserSettings;
import com.tapup.user_bff.model.UserSettingTracker;
import com.tapup.user_bff.model.caas.CollectionData;
import com.tapup.user_bff.model.caas.CollectionRetailerDetail;
import com.tapup.user_bff.repository.CollectionDataRepository;
import com.tapup.user_bff.repository.CollectionRetailerDetailRepository;
import com.tapup.user_bff.repository.LoanApprovalRepository;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.repository.OtpActionRepository;
import com.tapup.user_bff.repository.UserAccountRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.repository.UserSettingsRepository;
import com.tapup.user_bff.repository.UserSettingTrackerRepository;
import com.tapup.user_bff.security.dto.LoginRequest;
import com.tapup.user_bff.security.jwt.JwtTokenManager;
import com.tapup.user_bff.security.security_enum.UserRole;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.validator.routines.EmailValidator;
import org.apache.poi.ss.usermodel.Cell;
import org.apache.poi.ss.usermodel.CellStyle;
import org.apache.poi.ss.usermodel.Font;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.ss.usermodel.WorkbookFactory;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.apache.poi.xssf.usermodel.XSSFSheet;
import org.apache.poi.xssf.usermodel.XSSFCellStyle;
import org.apache.poi.xssf.usermodel.XSSFDataFormat;
import org.apache.pdfbox.pdmodel.PDDocument;
import org.apache.pdfbox.text.PDFTextStripper;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.text.DecimalFormat;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AdminService {

    private final SmsService smsService;
    private final UserService userService;
    private final RedisTemplate<String, String> redisTemplate;
    private final OtpActionRepository otpActionsRepository;
    private final LoanService loanService;
    private final RepaymentScheduleService repaymentScheduleService;
    private final UserRepository userRepository;
    private final UserSettingsRepository userSettingsRepository;
    private final UserSettingTrackerRepository userSettingTrackerRepository;
    private final LoansRepository loansRepository;
    private final LoanApprovalRepository loanApprovalRepository;
    private final JwtTokenManager jwtTokenManager;
    private final SubscriptionDetailsService subscriptionDetailsService;
    private final CollectionRetailerDetailRepository collectionRetailerDetailRepository;
    private final CollectionDataRepository collectionDataRepository;
    private final GeocodingService geocodingService;
    private final GptVisionService gptVisionService;
    private final H3Service h3Service;
    private final EmailService emailService;

    @Autowired
    private HttpSession session;

    @Autowired
    public AdminService(SmsService smsService,
                       UserService userService,
                       RedisTemplate<String, String> redisTemplate,
                       OtpActionRepository otpActionsRepository,
                       LoanService loanService,
                       RepaymentScheduleService repaymentScheduleService,
                       UserRepository userRepository,
                       UserSettingsRepository userSettingsRepository,
                       UserSettingTrackerRepository userSettingTrackerRepository,
                       LoansRepository loansRepository,
                       LoanApprovalRepository loanApprovalRepository,
                       JwtTokenManager jwtTokenManager,
                        SubscriptionDetailsService subscriptionDetailsService,
                        CollectionRetailerDetailRepository collectionRetailerDetailRepository,
                        CollectionDataRepository collectionDataRepository,
                        GeocodingService geocodingService,
                        GptVisionService gptVisionService,
                        H3Service h3Service,
                        EmailService emailService) {
        this.smsService = smsService;
        this.userService = userService;
        this.redisTemplate = redisTemplate;
        this.otpActionsRepository = otpActionsRepository;
        this.loanService = loanService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.userRepository = userRepository;
        this.userSettingsRepository = userSettingsRepository;
        this.userSettingTrackerRepository = userSettingTrackerRepository;
        this.loansRepository = loansRepository;
        this.loanApprovalRepository = loanApprovalRepository;
        this.jwtTokenManager = jwtTokenManager;
        this.subscriptionDetailsService = subscriptionDetailsService;
        this.collectionRetailerDetailRepository = collectionRetailerDetailRepository;
        this.collectionDataRepository = collectionDataRepository;
        this.geocodingService = geocodingService;
        this.gptVisionService = gptVisionService;
        this.h3Service = h3Service;
        this.emailService = emailService;
    }

    public SendOtpResponse sendOtp(SendOtpRequest request) throws ApplicationException {
        log.info("AdminService sendOtp - phoneNumber: {}", request.getPhoneNumber());
        
        // Fetch user object from phone number
        User user = userService.findByPhoneNumber(request.getPhoneNumber());
        if (user == null) {
            throw new ApplicationException("No User Found", HttpStatus.NOT_FOUND);
        }
        
        // Validate user role
        UserRole userRole = user.getUserRole();
        if (userRole != UserRole.ADMIN && userRole != UserRole.APPROVER && 
            userRole != UserRole.MANAGER && userRole != UserRole.VIEWER) {
            throw new ApplicationException("User does not have valid access, contact admin", HttpStatus.FORBIDDEN);
        }
        
        // Generate OTP
        Random random = new Random();
        String otp = String.format("%04d", random.nextInt(10000));
        
        // Use SmsService to send OTP
        boolean smsSuccess = smsService.otpSms(request.getPhoneNumber(), otp);
        
        // Prepare response
        SendOtpResponse response = new SendOtpResponse();
        response.setPhoneNumber(request.getPhoneNumber());
        
        if (smsSuccess) {
            saveOtpAction(OtpActionEnum.OTP_SENT_SUCCESS, otp, request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.TRUE);
            
            // Store OTP in Redis for verification
            redisTemplate.opsForValue().set("admin_" + request.getPhoneNumber(), otp);
            redisTemplate.expire("admin_" + request.getPhoneNumber(), 600, TimeUnit.SECONDS);
        } else {
            saveOtpAction(OtpActionEnum.OTP_SENT_FAILED, otp, request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.FALSE);
        }
        
        return response;
    }

    public VerifyOtpResponse verifyOtp(VerifyOtpRequest request) throws ApplicationException {
        log.info("AdminService verifyOtp - phoneNumber: {}", request.getPhoneNumber());
        
        if (StringUtils.isEmpty(request.getOtp())) {
            throw new ApplicationException("Bad Request : Blank OTP", HttpStatus.BAD_REQUEST);
        }
        if (StringUtils.isEmpty(request.getPhoneNumber())) {
            throw new ApplicationException("Bad Request : Blank Phone Number", HttpStatus.BAD_REQUEST);
        }
        
        VerifyOtpResponse response = new VerifyOtpResponse();
        response.setPhoneNumber(request.getPhoneNumber());
        
        // Handle test admin login verify otp flow
        if (request.getPhoneNumber().equals("0000000008")) {
            if (request.getOtp().equals("REDACTED_OTP")) {
                response.setIsSuccess(Boolean.TRUE);
                User user = userService.findByPhoneNumber("0000000004");
                if (user != null) {
                    UserDto userDto = UserDto.builder()
                            .id(user.getId())
                            .firstName(user.getFirstName())
                            .lastName(user.getLastName())
                            .userName(user.getUserName())
                            .phoneNumber(user.getPhoneNumber())
                            .email(user.getEmail())
                            .pan(user.getPan())
                            .aadhar(user.getAadhar())
                            .userRole(user.getUserRole())
                            .build();
                    response.setUserDto(userDto);
                    response.setAuthAction(AuthAction.LOGIN);
                    response.setUserState(UserState.KYC_COMPLETE);
                    String token = jwtTokenManager.generateToken(user);
                    response.setToken(token);
                    
                    saveOtpAction(OtpActionEnum.OTP_VERIFY_SUCCESS, request.getOtp(), request.getPhoneNumber(), null);
                    session.setAttribute("id", user.getId());
                    session.setAttribute("phoneNumber", user.getPhoneNumber());
                }
                return response;
            } else {
                response.setIsSuccess(Boolean.FALSE);
                saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
                return response;
            }
        }
        
        // Check OTP from Redis
        String storedOtp = redisTemplate.opsForValue().get("admin_" + request.getPhoneNumber());
        if (storedOtp == null) {
            response.setIsSuccess(Boolean.FALSE);
            saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
            throw new ApplicationException("OTP expired or not found", HttpStatus.BAD_REQUEST);
        }
        
        if (!storedOtp.equals(request.getOtp())) {
            response.setIsSuccess(Boolean.FALSE);
            saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
            throw new ApplicationException("Invalid OTP", HttpStatus.BAD_REQUEST);
        }
        
        // OTP is valid
        response.setIsSuccess(Boolean.TRUE);
        
        // Find admin user

        User user = null;
//        if(request.getPhoneNumber().equals("0000000005"))
//             user = userService.findByPhoneNumber("0000000006");
//        else
        user = userService.findByPhoneNumber(request.getPhoneNumber());

        if (user != null) {
            UserDto userDto = UserDto.builder()
                    .id(user.getId())
                    .firstName(user.getFirstName())
                    .lastName(user.getLastName())
                    .userName(user.getUserName())
                    .phoneNumber(user.getPhoneNumber())
                    .email(user.getEmail())
                    .pan(user.getPan())
                    .aadhar(user.getAadhar())
                    .userRole(user.getUserRole())
                    .build();

            String token = jwtTokenManager.generateToken(user);
            response.setToken(token);

            response.setUserDto(userDto);
            response.setAuthAction(AuthAction.LOGIN);
            response.setUserState(UserState.KYC_COMPLETE);
            
            saveOtpAction(OtpActionEnum.OTP_VERIFY_SUCCESS, request.getOtp(), request.getPhoneNumber(), null);
            session.setAttribute("id", user.getId());
            session.setAttribute("phoneNumber", user.getPhoneNumber());
            
            // Clear OTP from Redis after successful verification
            redisTemplate.delete("admin_" + request.getPhoneNumber());
        } else {
            response.setIsSuccess(Boolean.FALSE);
            saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
            throw new ApplicationException("User not found or insufficient privileges", HttpStatus.UNAUTHORIZED);
        }
        
        return response;
    }

    public GetTransactionsResponse getTransactionsResponse(Long userId, Map<String, String> params) throws ApplicationException {

        User user = userService.findById(userId);
        if(user == null)
            throw new ApplicationException("User not found", HttpStatus.BAD_REQUEST);

        // Global list to track all user IDs involved in transactions
        List<Long> allUserIds = new ArrayList<>();
        List<Loans> loans = new ArrayList<>();
        Page<Loans> loansPage = Page.empty();
        // Admin/owner has selecter a sales person so that sale's person id is will be used to fetch the transactions
        if(params.containsKey("lenderId")) {
            allUserIds.add(Long.valueOf(params.get("lenderId")));
            loansPage = loanService.getLoansByUserIds(allUserIds, params, Boolean.TRUE);
            loans = loansPage.getContent();
            log.info("Fetched {} loans for passed userid: {} and owned users", loans.size(), params.get("lenderId"));
        } else {
            // Check if user is owner and fetch loans for all users under this owner
            if (user.getIsOwner() != null && user.getIsOwner()) {
                // User is an owner, fetch all users where ownerId is current userId
                List<User> ownedUsers = userService.findByOwnerId(userId);
                log.info("User {} is an owner with {} owned users", userId, ownedUsers.size());

                // Collect all user IDs (owner + owned users)
                allUserIds.add(userId); // Include owner's own transactions
                ownedUsers.forEach(ownedUser -> allUserIds.add(ownedUser.getId()));

                // Get loans for all these users in a single efficient query
                loansPage = loanService.getLoansByUserIds(allUserIds, params, Boolean.TRUE);
                loans = loansPage.getContent();
                log.info("Fetched {} loans for owner and owned users", loans.size());
            } else {
                // User is not an owner, check if user has an ownerId
                if (user.getOwnerId() != null) {
                    // User is owned by someone, fetch all users under the same owner
                    List<User> siblingUsers = userService.findByOwnerId(user.getOwnerId());
                    log.info("User {} is owned by {}, found {} sibling users", userId, user.getOwnerId(), siblingUsers.size());

                    // Collect all user IDs (owner + all owned users including current user)
                    allUserIds.add(user.getOwnerId()); // Include owner's transactions
                    siblingUsers.forEach(siblingUser -> allUserIds.add(siblingUser.getId()));

                    // Get loans for all these users in a single efficient query
                    loansPage = loanService.getLoansByUserIds(allUserIds, params, Boolean.TRUE);
                    loans = loansPage.getContent();
                    log.info("Fetched {} loans for owner and all owned users", loans.size());
                } else {
                    // User is independent (no owner), use existing logic
                    allUserIds.add(userId); // Only include current user
                    loansPage = loanService.getLoansByParams(userId, params, Boolean.TRUE);
                    loans = loansPage.getContent();
                }
            }
        }


        Set<Long> userIds = new HashSet<>();
        Map<Long, String> userNameMap = new HashMap<>();
        List<TransactionDto> transactionDtos = new ArrayList<>();

        Map<Long, User> borrowerMap = new HashMap<>();
        Map<Long, User> lenderMap = new HashMap<>();
        Map<Long, User> lenderOwnerMap = new HashMap<>();

        for(Loans loan : loans) {

        //    log.info("loanid : {} , createdAt : {} , dueDate: {} ", loan.getId(), loan.createdAt, loan.getDueDate());
            User lender = null;
            User borrower = null;
            User lenderOwner = null;

            if(lenderMap.get(loan.getLenderId()) != null)
                lender = lenderMap.get(loan.getLenderId());
            else {
                lender = userService.findById(loan.getLenderId());
                lenderMap.put(loan.getLenderId(), lender);
            }

            if(borrowerMap.get(loan.getBorrowerId()) != null)
                borrower = borrowerMap.get(loan.getBorrowerId());
            else {
                borrower = userService.findById(loan.getBorrowerId());
                borrowerMap.put(loan.getBorrowerId(), borrower);
            }

            if(lender.getOwnerId() != null) {
                if(lenderOwnerMap.get(lender.getOwnerId()) != null) {
                    lenderOwner = lenderOwnerMap.get(lender.getOwnerId());
                } else {
                    lenderOwner = userService.findById(lender.getOwnerId());
                    lenderOwnerMap.put(lender.getOwnerId(), lenderOwner);
                }
            }
            
            String lenderName = lender.getFirstName();

            if(!StringUtils.isEmpty(lender.getLastName()))
                lenderName = lenderName + " " + lender.getLastName();

            if(StringUtils.isEmpty(lenderName))
                lenderName = lender.getPhoneNumber();



            String borrowerName = borrower.getFirstName();

            if(!StringUtils.isEmpty(borrower.getLastName()))
                borrowerName = borrowerName + " " + borrower.getLastName();

            if(StringUtils.isEmpty(borrowerName))
                borrowerName = borrower.getPhoneNumber();

            // Check for loan approval and create LoanApprovalDto
            LoanApprovalDto loanApprovalDto = null;
            Optional<LoanApproval> loanApprovalOptional = loanApprovalRepository.findByLoanId(loan.getId());
            if (loanApprovalOptional.isPresent()) {
                loanApprovalDto = LoanService.mapToLoanApprovalDto(loanApprovalOptional.get());
            }

            TransactionDto transactionDto = TransactionDto.builder()
                    .loanId(loan.getId())
                    .deliveryDate(loan.getDeliveryDate())
                    .amount(loan.getLoanAmount())
                    .dailyPayAmount(loan.getDailyPayAmount())
                    .paidAmount(BigDecimal.ZERO)
                    .pendingAmount(BigDecimal.ZERO)
                    .status(loan.getStatus())
                    .tenure(loan.getTenure())
                    .userId(loan.getLenderId())
                    .collectionBy(lenderName)
                    .phoneNumber(lender.getPhoneNumber())
                    .lenderPhoneNumber(lender.getPhoneNumber())
                    .lenderOwnBusinessName(lender.getBusinessName())
                    .borrowerPhoneNumber(borrower.getPhoneNumber())
                    .borrowerOwnBusinessName(borrower.getBusinessName())
                    .isPostPaid(loan.getIsPostPaid())
                    .key(loan.getKey())
                    .statusText(loan.getStatus())
                    .createdOn(loan.getCreatedAt())
                    .updatedOn(loan.getUpdatedAt())
                    .userCategory(lender.getCategory())
                    .borrowerBusinessName(loan.getBorrowerBusinessName())
                    .lenderRemarks(loan.getLenderRemarks())
                    .loanApproval(loanApprovalDto)
                    .finalPaymentDate(loan.getFinalPaymentDate())
                    .build();

            if(lender.getIsOwner() != null && lender.getIsOwner()) {
                transactionDto.setName(lenderName);
                transactionDto.setLenderBankAccountNo(lender.getBeneficiaryAccountNumber());
            }
            else if(lender.getOwnerId() != null) {
                User parentLenderObject = userService.findById(lender.getOwnerId());

                lenderName = parentLenderObject.getFirstName();
                if(!StringUtils.isEmpty(parentLenderObject.getLastName()))
                    lenderName = lenderName + " " + parentLenderObject.getLastName();

                transactionDto.setName(lenderName);
                transactionDto.setOwnerId(parentLenderObject.getId());
                transactionDto.setLenderBankAccountNo(lender.getBeneficiaryAccountNumber());
                transactionDto.setLenderPhoneNumber(parentLenderObject.getPhoneNumber());

            }

            transactionDto.setLenderName(lenderName);
            transactionDto.setBorrowerName(borrowerName);


            if(loan.getStatus().equals(LoanStatus.PAID.name())
                    || loan.getStatus().equals(LoanStatus.PAUSED.name())
                    || loan.getStatus().equals(LoanStatus.CANCELLED.name())) {
                transactionDto.setDueDate(null);
                transactionDto.setDeliveryDate(loan.getDeliveryDate());
            } else {
                // Fetch the nearest ACTIVE repayment schedule
                Optional<RepaymentSchedule> nearestSchedule = repaymentScheduleService.findNearestActiveSchedule(loan.getId());
                LocalDate dueDate = nearestSchedule.map(RepaymentSchedule::getUpdatedDateExpected).orElse(null);
                transactionDto.setDueDate(dueDate);
            }

            if(userId.equals(loan.getBorrowerId())) {
                transactionDto.setReceive(Boolean.FALSE);
                userIds.add(loan.getLenderId());
                transactionDto.setUserId(loan.getLenderId());
            }
            else if(userId.equals(loan.getLenderId()) || (lenderOwner != null && lenderOwner.getId().equals(lender.getOwnerId()))) {
                transactionDto.setReceive(Boolean.TRUE);
                userIds.add(loan.getBorrowerId());
                transactionDto.setUserId(loan.getBorrowerId());
            }

            transactionDtos.add(transactionDto);
        }

        List<String> payments = Arrays.asList("ACTIVE", "INITIATED", "FAILED","CANCELLED","PAUSED","EXPIRED");
        List<String> newPaymentParams = Arrays.asList("ACTIVE","FAILED","PAUSED");
        BigDecimal payAmount = repaymentScheduleService.aggregatePendingPayAmount(allUserIds, newPaymentParams);
        BigDecimal receiveAmount = repaymentScheduleService.aggregatePendingReceiveAmount(allUserIds, newPaymentParams);

        log.info("payAmount : {} ", payAmount);

        return GetTransactionsResponse.builder()
                .payAmount(payAmount)
                .receiveAmount(receiveAmount)
                .transactionDtos(transactionDtos)
                .totalElements(loansPage.getTotalElements())
                .build();
    }

    public void saveOtpAction(OtpActionEnum otpActionEnum, String otp, String phoneNumber, String email) {
        OtpAction otpAction = OtpAction.builder()
                .otp(otp)
                .phoneNumber(phoneNumber)
                .otpActionEnum(otpActionEnum)
                .email(email)
                .build();
        otpActionsRepository.save(otpAction);
    }

    public void updateUserStatus(Long userId, UserRole newRole) throws ApplicationException {
        log.info("AdminService updateUserStatus started with userId: {}, newRole: {}", userId, newRole);
        
        // Fetch user object
        User user = userRepository.findById(userId).orElse(null);
        if (user == null) {
            throw new ApplicationException("User not found with ID: " + userId, HttpStatus.NOT_FOUND);
        }
        
        // Set the new status
        user.setUserRole(newRole);
        userRepository.save(user);
        
        log.info("AdminService updateUserStatus completed for userId: {}, updated role to: {}", userId, newRole);
    }

    public User addUser(AddUserRequest request, Long loggedInUserId) throws ApplicationException {
        log.info("AdminService addUser started with request: {}, loggedInUserId: {}", request, loggedInUserId);
        
        // Validate user role - only allow specific UserRoles
        if (request.getUserRole() != UserRole.MANAGER && request.getUserRole() != UserRole.APPROVER && 
            request.getUserRole() != UserRole.VIEWER && request.getUserRole() != UserRole.SALES) {
            throw new ApplicationException("Invalid userRole. Allowed values: MANAGER, APPROVER, VIEWER, SALES", HttpStatus.BAD_REQUEST);
        }
        
        // Check if user exists by phone number
        User existingUserByPhone = userService.findByPhoneNumber(request.getPhoneNumber());
        if (existingUserByPhone != null) {
            throw new ApplicationException("User already exists, contact CirclePay team to validate", HttpStatus.CONFLICT);
        }
        
        // Check if user exists by email
        if (StringUtils.isNotEmpty(request.getEmail()) && userService.findByEmail(request.getEmail()).isPresent()) {
            throw new ApplicationException("User already exists, contact CirclePay team to validate", HttpStatus.CONFLICT);
        }
        
        // Get logged-in user to determine ownerId
        User loggedInUser = userService.findById(loggedInUserId);
        if (loggedInUser == null) {
            throw new ApplicationException("Logged-in user not found", HttpStatus.NOT_FOUND);
        }
        
        // Determine ownerId based on logged-in user's isOwner status
        Long ownerId;
        if (loggedInUser.getIsOwner() != null && loggedInUser.getIsOwner()) {
            // Logged-in user is owner, use their ID as ownerId
            ownerId = loggedInUserId;
        } else {
            // Logged-in user is not owner, use their ownerId
            ownerId = loggedInUser.getOwnerId();
            if (ownerId == null) {
                throw new ApplicationException("Cannot determine owner for user creation", HttpStatus.BAD_REQUEST);
            }
        }
        
        // Create user using UserService.createUserForOwner
        User newUser = userService.createUserForOwner(
                request.getPhoneNumber(),
                request.getFirstName(),
                request.getLastName(),
                request.getEmail(),
                request.getUserRole(),
                ownerId,
                loggedInUser.getBusinessName()
        );
        
        log.info("AdminService addUser completed - created user with ID: {} for owner: {}", newUser.getId(), ownerId);
        return newUser;
    }

    public UserSettings upsertUserSettings(UpsertUserSettingsRequest request, Long loggedInUserId) throws ApplicationException {
        log.info("AdminService upsertUserSettings started with request: {}, loggedInUserId: {}", request, loggedInUserId);
        
        // Get logged-in user to determine target userId
        User loggedInUser = userService.findById(loggedInUserId);
        if (loggedInUser == null) {
            throw new ApplicationException("Logged-in user not found", HttpStatus.NOT_FOUND);
        }
        
        // Determine target userId based on logged-in user's isOwner status
        Long targetUserId;
        if (loggedInUser.getIsOwner() != null && loggedInUser.getIsOwner()) {
            // Logged-in user is owner, use their ID as targetUserId
            targetUserId = loggedInUserId;
        } else {
            // Logged-in user is not owner, use their ownerId
            targetUserId = loggedInUser.getOwnerId();
            if (targetUserId == null) {
                throw new ApplicationException("Cannot determine target user for settings", HttpStatus.BAD_REQUEST);
            }
        }
        
        // Check if settings exist
        UserSettings existingSettings = null;
        String action;
        
        if (request.getUserSettingsId() != null) {
            existingSettings = userSettingsRepository.findById(request.getUserSettingsId()).orElse(null);
            if (existingSettings == null) {
                throw new ApplicationException("UserSettings not found with ID: " + request.getUserSettingsId(), HttpStatus.NOT_FOUND);
            }
            action = "UPDATE";
        } else {
            // Check if settings exist by userId
            existingSettings = userSettingsRepository.findByUserId(targetUserId).orElse(null);
            action = existingSettings != null ? "UPDATE" : "CREATE";
        }
        
        // Create deep copy of existing settings for tracking (if updating)
        UserSettings oldSettingsSnapshot = null;
        if (existingSettings != null) {
            oldSettingsSnapshot = UserSettings.builder()
                .userId(existingSettings.getUserId())
                .newCustomerRequireApproval(existingSettings.getNewCustomerRequireApproval())
                .alwaysRequireApproval(existingSettings.getAlwaysRequireApproval())
                .autoApproval(existingSettings.getAutoApproval())
                .firstPaymentNotification(existingSettings.getFirstPaymentNotification())
                .build();
        }
        
        // Create or update settings
        UserSettings userSettings;
        if (existingSettings != null) {
            // Update existing settings
            userSettings = existingSettings;
            userSettings.setNewCustomerRequireApproval(request.getNewCustomerRequireApproval() != null ? 
                request.getNewCustomerRequireApproval() : userSettings.getNewCustomerRequireApproval());
            userSettings.setAlwaysRequireApproval(request.getAlwaysRequireApproval() != null ? 
                request.getAlwaysRequireApproval() : userSettings.getAlwaysRequireApproval());
            userSettings.setAutoApproval(request.getAutoApproval() != null ? 
                request.getAutoApproval() : userSettings.getAutoApproval());
            userSettings.setFirstPaymentNotification(request.getFirstPaymentNotification() != null ? 
                request.getFirstPaymentNotification() : userSettings.getFirstPaymentNotification());
        } else {
            // Create new settings
            userSettings = UserSettings.builder()
                .userId(targetUserId)
                .newCustomerRequireApproval(request.getNewCustomerRequireApproval() != null ? 
                    request.getNewCustomerRequireApproval() : false)
                .alwaysRequireApproval(request.getAlwaysRequireApproval() != null ? 
                    request.getAlwaysRequireApproval() : false)
                .autoApproval(request.getAutoApproval() != null ? 
                    request.getAutoApproval() : true)
                .firstPaymentNotification(request.getFirstPaymentNotification() != null ? 
                    request.getFirstPaymentNotification() : false)
                .build();
        }
        
        // Save settings
        userSettings = userSettingsRepository.save(userSettings);
        
        // Create tracking record with JSON serialization
        ObjectMapper objectMapper = new ObjectMapper();
        String oldSettingsJson = null;
        String newSettingsJson = null;
        
        try {
            if (oldSettingsSnapshot != null) {
                oldSettingsJson = objectMapper.writeValueAsString(oldSettingsSnapshot);
            }
            newSettingsJson = objectMapper.writeValueAsString(userSettings);
        } catch (Exception e) {
            log.error("Error serializing UserSettings for tracking: {}", e.getMessage());
            // Continue without JSON serialization if there's an error
        }
        
        UserSettingTracker tracker = UserSettingTracker.builder()
            .userSettingsId(userSettings.getId())
            .actorId(loggedInUserId)
            .action(action)
            .oldSettingsJson(oldSettingsJson)
            .newSettingsJson(newSettingsJson)
            .build();
        
        userSettingTrackerRepository.save(tracker);
        
        log.info("AdminService upsertUserSettings completed - {} settings ID: {} for user: {}", 
            action, userSettings.getId(), targetUserId);
        return userSettings;
    }

    public void removeUser(RemoveUserRequest request, Long loggedInUserId) throws ApplicationException {
        log.info("AdminService removeUser started with request: {}, loggedInUserId: {}", request, loggedInUserId);
        
        // Check if user is trying to remove themselves
        if (loggedInUserId.equals(request.getUserId())) {
            throw new ApplicationException("Cannot remove your own account", HttpStatus.BAD_REQUEST);
        }
        
        // Get the user to be removed
        User userToRemove = userService.findById(request.getUserId());
        if (userToRemove == null) {
            throw new ApplicationException("User not found with ID: " + request.getUserId(), HttpStatus.NOT_FOUND);
        }
        
        // Check if user is trying to remove an ADMIN or owner
        if (userToRemove.getUserRole() == UserRole.ADMIN) {
            throw new ApplicationException("Cannot remove ADMIN user", HttpStatus.BAD_REQUEST);
        }
        
        if (userToRemove.getIsOwner() != null && userToRemove.getIsOwner()) {
            throw new ApplicationException("Cannot remove owner user", HttpStatus.BAD_REQUEST);
        }
        
        // Get logged-in user
        User loggedInUser = userService.findById(loggedInUserId);
        if (loggedInUser == null) {
            throw new ApplicationException("Logged-in user not found", HttpStatus.NOT_FOUND);
        }
        
        // Authorization check: loggedInUserId should be ownerId of userToRemove 
        // OR loggedInUserId ownerId should be equal to userToRemove ownerId
        boolean isAuthorized = false;




        // Check if loggedInUserId is the owner of userToRemove
        if (userToRemove.getOwnerId() != null && userToRemove.getOwnerId().equals(loggedInUserId)) {
            isAuthorized = true;
            log.info("Authorization granted: LoggedInUser {} is owner of user {}", loggedInUserId, request.getUserId());
        }
        // Check if both users have the same owner
        else if (loggedInUser.getOwnerId() != null && userToRemove.getOwnerId() != null && 
                 loggedInUser.getOwnerId().equals(userToRemove.getOwnerId())) {
            isAuthorized = true;
            log.info("Authorization granted: Both users have same owner {}", loggedInUser.getOwnerId());
        }
        
        if (!isAuthorized) {
            throw new ApplicationException("Not authorized to perform this action", HttpStatus.FORBIDDEN);
        }
        
        // Set isActive to false and userRole to USER
        userToRemove.setIsActive(false);
        userToRemove.setUserRole(UserRole.USER);
        
        // Save the user
        userRepository.save(userToRemove);
        
        log.info("AdminService removeUser completed - deactivated user: {}, set role to USER", request.getUserId());
    }

    public void processLoanAction(LoanActionRequest request, Long loggedInUserId) throws ApplicationException {
        log.info("AdminService processLoanAction started with request: {}, loggedInUserId: {}", request, loggedInUserId);
        
        // Get logged-in user details for remarks
        User loggedInUser = userService.findById(loggedInUserId);
        if (loggedInUser == null) {
            throw new ApplicationException("Logged-in user not found", HttpStatus.NOT_FOUND);
        }
        
        String userFullName = loggedInUser.getFirstName();
        if (!StringUtils.isEmpty(loggedInUser.getLastName())) {
            userFullName += " " + loggedInUser.getLastName();
        }
        
        // Process each loan ID in the list
        for (Long loanId : request.getLoanIds()) {
            // Fetch the loan by loanId
            Optional<Loans> loanOptional = loansRepository.findById(loanId);
            if (loanOptional.isEmpty()) {
                log.error("Loan not found with ID: {}", loanId);
                continue;
            }
            
            Loans loan = loanOptional.get();
            
            // Fetch the loan approval record
            Optional<LoanApproval> loanApprovalOptional = loanApprovalRepository.findByLoanId(loanId);
            if (loanApprovalOptional.isEmpty()) {
                log.error("Loan approval not found with ID: {}", loanId);
                continue;
            }
            
            LoanApproval loanApproval = loanApprovalOptional.get();
            
            // Process the action
            if ("APPROVE".equals(request.getAction())) {
                // Approve the loan
                loan.setIsApproved(true);
                loanApproval.setIsApproved(true);
                loanApproval.setContext("Approved by " + userFullName);
                loanApproval.setActionDate(LocalDate.now());
                loanApproval.setLastApprovalDate(LocalDate.now());
                
                log.info("Loan {} approved by user {}", loanId, loggedInUserId);
                
            } else if ("REJECT".equals(request.getAction())) {
                // Reject the loan
                loan.setStatus(LoanStatus.CANCELLED.name());
                loan.setIsApproved(null);

                loanApproval.setIsApproved(false);
                loanApproval.setContext("Rejected by " + userFullName);
                loanApproval.setLastApprovalDate(LocalDate.now());
                loanApproval.setActionDate(LocalDate.now());
                
                log.info("Loan {} rejected by user {}", loanId, loggedInUserId);

                try {
                    if(loan.getPartner().name().equals(PartnerEnum.CASHFREE.name()))
                        subscriptionDetailsService.cancelCashFreeSubscription(loan.getSubscriptionId());
                    if(loan.getPartner().name().equals(PartnerEnum.DECENTRO.name()))
                        subscriptionDetailsService.cancelDecentroSubscription(loan.getDecentroMandateId(), loanId);
                } catch (Exception ex) {
                    log.error("Error occurred during cancellation of subscription : {}", ex.getMessage());
                }
            }
            
            // Save both entities
            loansRepository.save(loan);
            loanApprovalRepository.save(loanApproval);
        }
        
        log.info("AdminService processLoanAction completed for {} loans, action: {}", request.getLoanIds().size(), request.getAction());
    }

    public ByteArrayInputStream downloadTransactionsAsExcel(Long userId, Map<String, String> queryParams) throws ApplicationException {
        log.info("AdminService downloadTransactionsAsExcel started with userId: {}, queryParams: {}", userId, queryParams);
        
        try {
            // For download, we need to provide pagination params to avoid null parsing errors
            // but we'll use large values to get all data
            Map<String, String> downloadParams = new HashMap<>(queryParams);
            if (!downloadParams.containsKey("pageNumber")) {
                downloadParams.put("pageNumber", "0");
            }
            if (!downloadParams.containsKey("pageSize")) {
                downloadParams.put("pageSize", "10000"); // Large page size to get all data
            }
            
            // Get transactions response (with large page size for download)
            GetTransactionsResponse response = getTransactionsResponse(userId, downloadParams);
            List<TransactionDto> transactions = response.getTransactionDtos();
            
            // Create Excel workbook
            XSSFWorkbook workbook = new XSSFWorkbook();
            XSSFSheet sheet = workbook.createSheet("Transactions");
            
            // Create header row
            Row headerRow = sheet.createRow(0);
            headerRow.createCell(0).setCellValue("Shop/Business Name");
            headerRow.createCell(1).setCellValue("Phone");
            headerRow.createCell(2).setCellValue("Salesman");
            headerRow.createCell(3).setCellValue("Amount");
            headerRow.createCell(4).setCellValue("Setup Date");
            headerRow.createCell(5).setCellValue("Due Date");
            headerRow.createCell(6).setCellValue("Status");
            headerRow.createCell(7).setCellValue("Approval");
            
            // Create cell style for currency formatting
            XSSFCellStyle currencyStyle = workbook.createCellStyle();
            XSSFDataFormat dataFormat = workbook.createDataFormat();
            currencyStyle.setDataFormat(dataFormat.getFormat("₹#,##0.00"));
            
            // Create cell style for date formatting
            XSSFCellStyle dateStyle = workbook.createCellStyle();
            dateStyle.setDataFormat(dataFormat.getFormat("dd MMM yyyy"));
            
            // Date formatter for string dates
            DateTimeFormatter dateFormatter = DateTimeFormatter.ofPattern("dd MMM yyyy");
            
            // Populate data rows
            int rowNum = 1;
            for (TransactionDto transaction : transactions) {
                Row row = sheet.createRow(rowNum++);
                
                // Shop/Business Name
                row.createCell(0).setCellValue(transaction.getBorrowerBusinessName() != null ? 
                    transaction.getBorrowerBusinessName() : "");
                
                // Phone
                row.createCell(1).setCellValue(transaction.getBorrowerPhoneNumber() != null ? 
                    transaction.getBorrowerPhoneNumber() : "");
                
                // Salesman
                row.createCell(2).setCellValue(transaction.getCollectionBy() != null ? 
                    transaction.getCollectionBy() : "");
                
                // Amount with currency formatting
                if (transaction.getAmount() != null) {
                    Cell amountCell = row.createCell(3);
                    amountCell.setCellValue(transaction.getAmount().doubleValue());
                    amountCell.setCellStyle(currencyStyle);
                } else {
                    row.createCell(3).setCellValue("");
                }
                
                // Setup Date (createdOn is a Date object)
                if (transaction.getCreatedOn() != null) {
                    Cell setupDateCell = row.createCell(4);
                    try {
                        // Convert Date to LocalDate
                        LocalDate setupDate = transaction.getCreatedOn().toInstant()
                            .atZone(java.time.ZoneId.systemDefault()).toLocalDate();
                        setupDateCell.setCellValue(setupDate.format(dateFormatter));
                    } catch (Exception e) {
                        setupDateCell.setCellValue(transaction.getCreatedOn().toString());
                    }
                } else {
                    row.createCell(4).setCellValue("");
                }
                
                // Due Date (dueDate is already a LocalDate)
                if (transaction.getDueDate() != null) {
                    Cell dueDateCell = row.createCell(5);
                    try {
                        dueDateCell.setCellValue(transaction.getDueDate().format(dateFormatter));
                    } catch (Exception e) {
                        dueDateCell.setCellValue(transaction.getDueDate().toString());
                    }
                } else {
                    row.createCell(5).setCellValue("");
                }
                
                // Status
                row.createCell(6).setCellValue(transaction.getStatus() != null ? 
                    transaction.getStatus() : "");
                
                // Approval
                if (transaction.getLoanApproval() != null && transaction.getLoanApproval().getContext() != null) {
                    row.createCell(7).setCellValue(transaction.getLoanApproval().getContext());
                } else {
                    row.createCell(7).setCellValue("Auto-Approved (trusted customer)");
                }
            }
            
            // Auto-size columns
            for (int i = 0; i < 8; i++) {
                sheet.autoSizeColumn(i);
            }
            
            // Write workbook to ByteArrayOutputStream
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            workbook.close();
            
            log.info("AdminService downloadTransactionsAsExcel completed with {} transactions", transactions.size());
            
            return new ByteArrayInputStream(outputStream.toByteArray());
            
        } catch (Exception e) {
            log.error("Error generating Excel file: {}", e.getMessage(), e);
            throw new ApplicationException("Error generating Excel file: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    public Loans updateLoanRemarks(Long loanId, String remarks, Long loggedInUserId) throws ApplicationException {
        log.info("AdminService updateLoanRemarks started with loanId: {}, remarks: {}, loggedInUserId: {}",
                loanId, remarks, loggedInUserId);

        // Fetch loan object
        Optional<Loans> optionalLoan = loanService.getLoansById(loanId);
        if (optionalLoan.isEmpty()) {
            throw new ApplicationException("Loan not found with ID: " + loanId, HttpStatus.NOT_FOUND);
        }

        Loans loan = optionalLoan.get();

        // ADMIN and MANAGER can update remarks for any loan without authorization checks
        // as they have administrative privileges

        // Update loan remarks
        loan.setLenderRemarks(remarks);
        Loans updatedLoan = loanService.saveLoansObj(loan);

        log.info("Successfully updated remarks for loan ID: {} by admin user: {}", loanId, loggedInUserId);
        return updatedLoan;
    }

    /**
     * Process Excel file and create CollectionRetailerDetail and CollectionData entries
     * @param excelFile ByteArrayInputStream of the Excel file
     * @param lenderId The lender ID
     * @return Map with success count and list of created entries
     * @throws ApplicationException if processing fails
     */
    public Map<String, Object> processCollectionExcel(ByteArrayInputStream excelFile, Long lenderId) throws ApplicationException {
        log.info("AdminService processCollectionExcel started with lenderId: {}", lenderId);

        try {
            // Fetch lender user
            User lender = userService.findById(lenderId);
            if (lender == null) {
                throw new ApplicationException("Lender not found with ID: " + lenderId, HttpStatus.NOT_FOUND);
            }

            String lenderName = lender.getBusinessName();
            if (StringUtils.isEmpty(lenderName)) {
                lenderName = lender.getFirstName();
                if (!StringUtils.isEmpty(lender.getLastName())) {
                    lenderName += " " + lender.getLastName();
                }
            }

            // Read Excel file (supports both .xls and .xlsx formats)
            Workbook workbook = WorkbookFactory.create(excelFile);
            Sheet sheet = workbook.getSheetAt(0); // Get first sheet

            int partyNameRowIndex = -1;
            int totalRows = sheet.getPhysicalNumberOfRows();

            // Find the row with "Party Name" in column A
            for (int i = 0; i < totalRows; i++) {
                Row row = sheet.getRow(i);
                if (row != null) {
                    Cell cell = row.getCell(0); // Column A
                    if (cell != null) {
                        String cellValue = cell.toString().trim();
                        if (cellValue.equalsIgnoreCase("Party Name")) {
                            partyNameRowIndex = i;
                            log.info("Found 'Party Name' at row index: {}", partyNameRowIndex);
                            break;
                        }
                    }
                }
            }

            if (partyNameRowIndex == -1) {
                throw new ApplicationException("'Party Name' header not found in column A", HttpStatus.BAD_REQUEST);
            }

            // Process all rows after "Party Name" row
            int retailerCreatedCount = 0;
            int retailerSkippedCount = 0;
            int collectionDataCreatedCount = 0;
            List<String> createdEntries = new ArrayList<>();

            CollectionRetailerDetail currentRetailerDetail = null;

            for (int i = partyNameRowIndex + 1; i < totalRows; i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                Cell columnACell = row.getCell(0); // Column A - Party Name
                String partyName = getCellValueAsString(columnACell);

                // Check if this row has a party name (new retailer)
                if (!StringUtils.isEmpty(partyName)) {
                    log.info("Processing party name: {}", partyName);

                    // Get totalAmount from column F
                    Cell columnFCell = row.getCell(5); // Column F (index 5)
                    Double totalAmount = getCellValueAsDouble(columnFCell);

                    // Check if entry already exists
                    Optional<CollectionRetailerDetail> existingEntry =
                        collectionRetailerDetailRepository.findByBorrowerBusinessNameAndLenderId(partyName, lenderId);

                    if (existingEntry.isPresent()) {
                        log.info("Entry already exists for borrowerBusinessName: {}, using existing", partyName);
                        currentRetailerDetail = existingEntry.get();

                        // Update totalAmount if provided
                        if (totalAmount != null) {
                            currentRetailerDetail.setTotalAmount(totalAmount);
                            currentRetailerDetail.setCompleted(Boolean.FALSE);
                            currentRetailerDetail.setStatus(null);
                            collectionRetailerDetailRepository.save(currentRetailerDetail);

                            if (currentRetailerDetail.getLatitude() != null && currentRetailerDetail.getLongitude() != null) {
                                // Update H3 indexing for the retailer (existing coordinates from previous agent verification)
                                try {
                                    h3Service.updateRetailerH3Index(currentRetailerDetail.getId(),
                                            currentRetailerDetail.getLatitude(), currentRetailerDetail.getLongitude(), true);
                                } catch (Exception e) {
                                    log.error("H3Service error updating H3 index for retailerId: {}, lat: {}, lng: {}, error: {}",
                                            currentRetailerDetail.getId(), currentRetailerDetail.getLatitude(),
                                            currentRetailerDetail.getLongitude(), e.getMessage(), e);
                                    emailService.sendErrorNotification(
                                            "ops@example.com",
                                            "H3Service Error - updateRetailerH3Index (Excel Upload)",
                                            e,
                                            "production-server-1",
                                            "Production",
                                            "AdminService"
                                    );
                                }
                            }

                            log.info("Updated totalAmount for existing retailer: {}", partyName);
                        } else
                            retailerSkippedCount++;
                    } else {
                        // Create new CollectionRetailerDetail entry
                        currentRetailerDetail = CollectionRetailerDetail.builder()
                                .lenderId(lenderId)
                                .borrowerBusinessName(partyName)
                                .lenderName(lenderName)
                                .lenderPhoneNumber(lender.getPhoneNumber())
                                .totalAmount(totalAmount)
                                .completed(Boolean.FALSE)
                                .status(null)
                                .build();

                        currentRetailerDetail = collectionRetailerDetailRepository.save(currentRetailerDetail);
                        retailerCreatedCount++;
                        createdEntries.add(partyName);
                        log.info("Created CollectionRetailerDetail for borrowerBusinessName: {}, totalAmount: {}",
                                partyName, totalAmount);
                    }
                }
                // This row has bill details (column A is empty, but has bill data)
                else if (currentRetailerDetail != null) {
                    // Extract bill details from columns B, C, D, E, H, K
                    Cell billNoCell = row.getCell(1);      // Column B
                    Cell billDateCell = row.getCell(2);    // Column C
                    Cell billAmtCell = row.getCell(3);     // Column D
                    Cell receivedCell = row.getCell(4);    // Column E
                    Cell dueDateCell = row.getCell(7);     // Column H
                    Cell remarksCell = row.getCell(10);    // Column K

                    String billNo = getCellValueAsString(billNoCell);
                    LocalDate billDate = getCellValueAsLocalDate(billDateCell);
                    Double billAmount = getCellValueAsDouble(billAmtCell);
                    Double receivedAmount = getCellValueAsDouble(receivedCell);
                    LocalDate dueDate = getCellValueAsLocalDate(dueDateCell);
                    String remarks = getCellValueAsString(remarksCell);

                    // Only process CollectionData if we have at least billNo or billAmount
                    if (!StringUtils.isEmpty(billNo) || billAmount != null) {

                        billNo = billNo.replace("*", "").replace("#","").trim();

                        LocalDate today = LocalDate.now();

                        // Check if entry already exists for today
                        Optional<CollectionData> existingDataOptional =
                            collectionDataRepository.findByBillNoAndCollectionRetailerDetailIdAndCollectionDate(
                                billNo, currentRetailerDetail.getId(), today);

                        if (existingDataOptional.isPresent()) {
                            // Update existing entry
                            CollectionData existingData = existingDataOptional.get();
                            existingData.setBillDate(billDate);
                            existingData.setBillAmount(billAmount);
                            existingData.setReceivedAmount(receivedAmount);
                            existingData.setDueDate(dueDate);
                            existingData.setRemarks(remarks);

                            collectionDataRepository.save(existingData);
                            log.info("Updated existing CollectionData for retailer ID: {}, billNo: {}, amount: {}",
                                    currentRetailerDetail.getId(), billNo, billAmount);
                        } else {
                            // Create new entry
                            CollectionData collectionData = CollectionData.builder()
                                    .collectionRetailerDetailId(currentRetailerDetail.getId())
                                    .billNo(billNo)
                                    .billDate(billDate)
                                    .billAmount(billAmount)
                                    .receivedAmount(receivedAmount)
                                    .dueDate(dueDate)
                                    .remarks(remarks)
                                    .collectionDate(today)
                                    .lenderId(lenderId)
                                    .build();

                            collectionDataRepository.save(collectionData);
                            collectionDataCreatedCount++;
                            log.info("Created CollectionData for retailer ID: {}, billNo: {}, amount: {}",
                                    currentRetailerDetail.getId(), billNo, billAmount);
                        }
                    }
                }
            }

            workbook.close();

            log.info("AdminService processCollectionExcel completed - Retailers Created: {}, Skipped: {}, Collection Data Created: {}",
                    retailerCreatedCount, retailerSkippedCount, collectionDataCreatedCount);

            Map<String, Object> result = new HashMap<>();
            result.put("retailersCreated", retailerCreatedCount);
            result.put("retailersSkipped", retailerSkippedCount);
            result.put("collectionDataCreated", collectionDataCreatedCount);
            result.put("createdEntries", createdEntries);
            return result;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing Excel file: {}", e.getMessage(), e);
            throw new ApplicationException("Error processing Excel file: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Helper method to get cell value as String
     */
    private String getCellValueAsString(Cell cell) {
        if (cell == null) {
            return null;
        }

        switch (cell.getCellType()) {
            case STRING:
                return cell.getStringCellValue().trim();
            case NUMERIC:
                // Check if it's a date
                if (org.apache.poi.ss.usermodel.DateUtil.isCellDateFormatted(cell)) {
                    return cell.getLocalDateTimeCellValue().toLocalDate().toString();
                }
                return String.valueOf((long) cell.getNumericCellValue());
            case BOOLEAN:
                return String.valueOf(cell.getBooleanCellValue());
            case FORMULA:
                return cell.getCellFormula();
            default:
                return null;
        }
    }

    /**
     * Helper method to get cell value as Double
     */
    private Double getCellValueAsDouble(Cell cell) {
        if (cell == null) {
            return null;
        }

        try {
            switch (cell.getCellType()) {
                case NUMERIC:
                    return cell.getNumericCellValue();
                case STRING:
                    String value = cell.getStringCellValue().trim();
                    if (StringUtils.isEmpty(value)) {
                        return null;
                    }
                    // Remove currency symbols and commas
                    value = value.replaceAll("[₹$,]", "").trim();
                    return Double.parseDouble(value);
                default:
                    return null;
            }
        } catch (Exception e) {
            log.warn("Error parsing cell as double: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Helper method to get cell value as LocalDate
     */
    private LocalDate getCellValueAsLocalDate(Cell cell) {
        if (cell == null) {
            return null;
        }

        try {
            switch (cell.getCellType()) {
                case NUMERIC:
                    if (org.apache.poi.ss.usermodel.DateUtil.isCellDateFormatted(cell)) {
                        return cell.getLocalDateTimeCellValue().toLocalDate();
                    }
                    return null;
                case STRING:
                    String value = cell.getStringCellValue().trim();
                    if (StringUtils.isEmpty(value)) {
                        return null;
                    }
                    // Try common date formats
                    DateTimeFormatter[] formatters = {
                        DateTimeFormatter.ofPattern("dd/MM/yyyy"),
                        DateTimeFormatter.ofPattern("dd-MM-yyyy"),
                        DateTimeFormatter.ofPattern("yyyy-MM-dd"),
                        DateTimeFormatter.ofPattern("dd MMM yyyy"),
                        DateTimeFormatter.ofPattern("dd-MMM-yy", java.util.Locale.ENGLISH),  // 06-Jul-23
                        DateTimeFormatter.ofPattern("dd-MMM-yyyy", java.util.Locale.ENGLISH) // 06-Jul-2023
                    };

                    for (DateTimeFormatter formatter : formatters) {
                        try {
                            return LocalDate.parse(value, formatter);
                        } catch (Exception ignored) {
                        }
                    }
                    return null;
                default:
                    return null;
            }
        } catch (Exception e) {
            log.warn("Error parsing cell as LocalDate: {}", e.getMessage());
            return null;
        }
    }

    /**
     * Process Excel file to extract and update collection retailer addresses
     * @param excelFile ByteArrayInputStream of the Excel file
     * @param lenderId The lender ID to filter collection data
     * @return Map with update count and details
     * @throws ApplicationException if processing fails
     */
    public Map<String, Object> processCollectionAddresses(ByteArrayInputStream excelFile, Long lenderId) throws ApplicationException {
        log.info("AdminService processCollectionAddresses started with lenderId: {}", lenderId);

        try {
            // Read Excel file (supports both .xls and .xlsx formats)
            Workbook workbook = WorkbookFactory.create(excelFile);
            Sheet sheet = workbook.getSheetAt(0); // Get first sheet

            int partyNameRowIndex = -1;
            int totalRows = sheet.getPhysicalNumberOfRows();

            LocalDate today = LocalDate.now();

            // Find the row with "PARTY NAME" in column A
            for (int i = 0; i < totalRows; i++) {
                Row row = sheet.getRow(i);
                if (row != null) {
                    Cell cell = row.getCell(0); // Column A
                    if (cell != null) {
                        String cellValue = cell.toString().trim();
                        if (cellValue.equalsIgnoreCase("PARTY NAME")) {
                            partyNameRowIndex = i;
                            log.info("Found 'PARTY NAME' at row index: {}", partyNameRowIndex);
                            break;
                        }
                    }
                }
            }

            if (partyNameRowIndex == -1) {
                throw new ApplicationException("'PARTY NAME' header not found in column A", HttpStatus.BAD_REQUEST);
            }

            // Map to store retailer ID -> address string
            Map<Long, StringBuilder> retailerAddressMap = new HashMap<>();
            Long currentRetailerId = null;

            // Process all rows after "PARTY NAME" row
            for (int i = partyNameRowIndex + 1; i < totalRows; i++) {
                Row row = sheet.getRow(i);
                if (row == null) {
                    continue;
                }

                Cell columnACell = row.getCell(0); // Column A - Address data
                Cell columnBCell = row.getCell(1); // Column B - Invoice number

                String columnAValue = getCellValueAsString(columnACell);
                String columnBValue = getCellValueAsString(columnBCell);

                // Skip if both columns are empty
                if (StringUtils.isEmpty(columnAValue) && StringUtils.isEmpty(columnBValue)) {
                    continue;
                }

                // Check if column B has invoice number
                if (!StringUtils.isEmpty(columnBValue)) {
                    // Remove # from invoice number
                    String invoiceNumber = columnBValue.replace("#", "").trim();

                    if(invoiceNumber.equalsIgnoreCase("MAR") && currentRetailerId != null ) {

                        retailerAddressMap.computeIfAbsent(currentRetailerId, k -> new StringBuilder())
                                .append(columnAValue).append(" ");

                    } else if (!StringUtils.isEmpty(invoiceNumber) && !invoiceNumber.equalsIgnoreCase("0")) {
                        // Fetch CollectionData by invoice number and lenderId (using LIKE to match partial billNo)
                        Optional<CollectionData> collectionDataOptional =
                            collectionDataRepository.findByBillNoLikeAndLenderIdAndCollectionDate(invoiceNumber, lenderId, today);

                        if (collectionDataOptional.isPresent()) {
                            CollectionData collectionData = collectionDataOptional.get();
                            currentRetailerId = collectionData.getCollectionRetailerDetailId();

                            log.info("Found invoice: {}, retailer ID: {}", invoiceNumber, currentRetailerId);

                            // Add or append to address map
                            if (!StringUtils.isEmpty(columnAValue)) {
                                retailerAddressMap.computeIfAbsent(currentRetailerId, k -> new StringBuilder())
                                    .append(columnAValue).append(" ");
                            }
                        } else {
                            log.warn("Invoice number {} not found for lenderId: {}", invoiceNumber, lenderId);
                            currentRetailerId = null; // Reset current retailer
                        }
                    }
                }
                // Column B is blank - append to current retailer's address
                else if (StringUtils.isEmpty(columnBValue)
                        && currentRetailerId != null
                        && !StringUtils.isEmpty(columnAValue)) {
                    retailerAddressMap.get(currentRetailerId)
                        .append(columnAValue).append(" ");
                }
            }

            workbook.close();

            // Clean and update addresses
            int updatedCount = 0;
            List<Long> updatedRetailerIds = new ArrayList<>();

            for (Map.Entry<Long, StringBuilder> entry : retailerAddressMap.entrySet()) {
                Long retailerId = entry.getKey();
                String rawAddress = entry.getValue().toString();

                // Clean the address
                String cleanedAddress = cleanMargAddress(rawAddress);

                if (!StringUtils.isEmpty(cleanedAddress)) {
                    // Fetch and update CollectionRetailerDetail
                    Optional<CollectionRetailerDetail> retailerOptional =
                        collectionRetailerDetailRepository.findById(retailerId);

                    if (retailerOptional.isPresent() && StringUtils.isEmpty(retailerOptional.get().getAddress())) {
                        CollectionRetailerDetail retailer = retailerOptional.get();

                        // Normalize address using OpenAI
                        String addressForGeocoding = cleanedAddress;
                        GptVisionService.NormalizedAddressResult normalizedResult =
                            gptVisionService.normalizeAddress(retailer.getBorrowerBusinessName(), cleanedAddress);
                        if (normalizedResult != null && normalizedResult.getAddress() != null) {
                            retailer.setAddress(normalizedResult.getAddress());
                            addressForGeocoding = normalizedResult.getAddress();
                            if (!StringUtils.isEmpty(normalizedResult.getPhoneNumber()) && normalizedResult.getPhoneNumber().length() > 8) {
                                retailer.setBorrowerPhoneNumber(normalizedResult.getPhoneNumber());
                                log.info("Updated phone number for retailer ID: {} from address normalization", retailerId);
                            }
                        } else {
                            retailer.setAddress(cleanedAddress);
                        }

                        // Fetch latitude and longitude from Google Maps Geocoding API
//                        GeocodingService.GeocodingResult geoResult = geocodingService.getCoordinates(addressForGeocoding);
//                        if (geoResult != null && geoResult.isSuccess()) {
//                            retailer.setLatitude(geoResult.getLatitude());
//                            retailer.setLongitude(geoResult.getLongitude());
//                            retailer.setGeoCodeFailureReason(null); // Clear any previous failure reason
//                            log.info("Geocoding successful for retailer ID: {}, lat: {}, lng: {}",
//                                    retailerId, geoResult.getLatitude(), geoResult.getLongitude());
//                        } else {
//                            String failureReason = (geoResult != null) ? geoResult.getFailureReason() : "Unknown error";
//                            retailer.setGeoCodeFailureReason(failureReason);
//                            log.warn("Geocoding failed for retailer ID: {}, address: '{}', reason: {}",
//                                    retailerId, cleanedAddress, failureReason);
//                        }

                        collectionRetailerDetailRepository.save(retailer);

                        updatedCount++;
                        updatedRetailerIds.add(retailerId);
                        log.info("Updated address for retailer ID: {}, address: {}", retailerId, cleanedAddress);
                    }
                }
            }

            log.info("AdminService processCollectionAddresses completed - Updated: {}", updatedCount);

            Map<String, Object> result = new HashMap<>();
            result.put("updatedCount", updatedCount);
            result.put("updatedRetailerIds", updatedRetailerIds);
            return result;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing collection addresses: {}", e.getMessage(), e);
            throw new ApplicationException("Error processing collection addresses: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Clean address string by removing receipt codes and other junk
     */
    private String cleanMargAddress(String rawAddress) {
        if (StringUtils.isEmpty(rawAddress)) {
            return null;
        }

        String cleaned = rawAddress;

        // Extract phone numbers (10 digits) before cleaning
        String phoneNumber = null;
        java.util.regex.Pattern phonePattern = java.util.regex.Pattern.compile("\\b\\d{10}\\b");
        java.util.regex.Matcher phoneMatcher = phonePattern.matcher(cleaned);
        if (phoneMatcher.find()) {
            phoneNumber = phoneMatcher.group();
        }

        // Remove invoice patterns: G12345# dd-mm amount (e.g., G20420# 01-12 1348)
        cleaned = cleaned.replaceAll("[GM]\\d+#\\s*\\d{1,2}-\\d{1,2}\\s*\\d+", " ");

        // Remove standalone invoice numbers: G12345# or M12345#
        cleaned = cleaned.replaceAll("[GM]\\d+#", " ");

        // Remove receipt codes patterns: {Rcpt:...}, {R...}
        cleaned = cleaned.replaceAll("\\{Rcpt:[^}]*}", " ");
        cleaned = cleaned.replaceAll("\\{R[^}]*}", " ");

        // Remove dates in common formats (dd/mm/yyyy, dd-mm-yyyy, dd-mm)
        cleaned = cleaned.replaceAll("\\d{1,2}[/-]\\d{1,2}([/-]\\d{2,4})?", " ");

        // Remove standalone numbers that look like amounts (₹ symbol followed by numbers or just large numbers)
        cleaned = cleaned.replaceAll("₹\\s*\\d+[,\\d]*(\\.\\d+)?", " ");
        cleaned = cleaned.replaceAll("\\b\\d{4,}\\b(?!\\d)", " "); // Remove 4+ digit numbers (amounts) but not phone numbers

        // Remove common fragments
        cleaned = cleaned.replaceAll("\\bMr\\.?\\b", " ");
        cleaned = cleaned.replaceAll("\\bPh\\.?", " ");
        cleaned = cleaned.replaceAll("\\bAM\\b", " "); // AM from timestamp

        // Remove multiple spaces
        cleaned = cleaned.replaceAll("\\s+", " ").trim();

        // Append phone number back if found
        if (phoneNumber != null && !cleaned.contains(phoneNumber)) {
            cleaned = cleaned + " " + phoneNumber;
        }

        return cleaned.trim();
    }

    /**
     * Process PDF file to extract and create CollectionRetailerDetail and CollectionData entries
     * @param pdfFile ByteArrayInputStream of the PDF file
     * @param lenderId The lender ID to associate with the entries
     * @return Map with created/updated counts
     * @throws ApplicationException if processing fails
     */
    public Map<String, Object> processCollectionPdf(ByteArrayInputStream pdfFile, Long lenderId) throws ApplicationException {
        log.info("AdminService processCollectionPdf started with lenderId: {}", lenderId);

        try {
            // Fetch lender user
            User lender = userService.findById(lenderId);
            if (lender == null) {
                throw new ApplicationException("Lender not found with ID: " + lenderId, HttpStatus.NOT_FOUND);
            }

            String lenderName = lender.getBusinessName();
            if (StringUtils.isEmpty(lenderName)) {
                lenderName = lender.getFirstName();
                if (!StringUtils.isEmpty(lender.getLastName())) {
                    lenderName += " " + lender.getLastName();
                }
            }

            // Extract text from PDF
            PDDocument document = PDDocument.load(pdfFile);
            PDFTextStripper stripper = new PDFTextStripper();
            String pdfText = stripper.getText(document);
            document.close();

            log.info("Extracted {} characters from PDF", pdfText.length());

            // Split into lines
            String[] lines = pdfText.split("\\r?\\n");

            int retailersCreated = 0;
            int retailersSkipped = 0;
            int collectionDataCreated = 0;
            List<String> createdEntries = new ArrayList<>();

            CollectionRetailerDetail currentRetailer = null;
            StringBuilder addressBuilder = new StringBuilder();
            String currentPartyName = null;
            Double totalAmount = null;

            // Invoice pattern: G14287# 22-09 2687 or G14287 22-09 2687
            java.util.regex.Pattern invoicePattern = java.util.regex.Pattern.compile("([GM]\\d+)#?\\s+(\\d{2}-\\d{2})\\s+(\\d+(?:\\.\\d+)?)");

            for (String line : lines) {
                String trimmedLine = line.trim();

                // Skip empty lines, header lines, and separator lines
                if (StringUtils.isEmpty(trimmedLine) ||
                    trimmedLine.startsWith("---") ||
                    trimmedLine.startsWith("PARTY NAME") ||
                    trimmedLine.contains("GARG MEDICOS") ||
                    trimmedLine.contains("OUTSTANDING AS ON")) {
                    continue;
                }

                // Check if line starts with '-' (address line)
                if (trimmedLine.startsWith("-")) {
                    // Address line
                    String addressPart = trimmedLine.substring(1).trim();
                    addressBuilder.append(addressPart).append(" ");
                    continue;
                }

                // Check if line contains "End of Report" or similar
                if (trimmedLine.contains("End of Report") || trimmedLine.contains("***")) {
                    break;
                }

                // Check if this line has invoice data
                java.util.regex.Matcher invoiceMatcher = invoicePattern.matcher(trimmedLine);
                boolean hasInvoiceData = invoiceMatcher.find();

                if (hasInvoiceData) {
                    // This line contains invoice data
                    // If we haven't created retailer yet and have a party name, create it now
                    if (currentRetailer == null && currentPartyName != null) {
                        String cleanedAddress = cleanMargAddress(addressBuilder.toString());

                        // Check if retailer exists
                        Optional<CollectionRetailerDetail> existingRetailer =
                            collectionRetailerDetailRepository.findByBorrowerBusinessName(currentPartyName);

                        if (existingRetailer.isPresent()) {
                            currentRetailer = existingRetailer.get();
                            if (totalAmount != null) {
                                currentRetailer.setTotalAmount(totalAmount);
                            }
                            if (StringUtils.isEmpty(currentRetailer.getAddress())) {
                                currentRetailer.setAddress(cleanedAddress);
                            }
                            collectionRetailerDetailRepository.save(currentRetailer);
                            retailersSkipped++;
                        } else {
                            currentRetailer = CollectionRetailerDetail.builder()
                                .lenderId(lenderId)
                                .borrowerBusinessName(currentPartyName)
                                .lenderName(lenderName)
                                .lenderPhoneNumber(lender.getPhoneNumber())
                                .address(cleanedAddress)
                                .totalAmount(totalAmount)
                                .build();
                            currentRetailer = collectionRetailerDetailRepository.save(currentRetailer);
                            retailersCreated++;
                            createdEntries.add(currentPartyName);
                            log.info("Created retailer: {}", currentPartyName);
                        }
                    }

                    // Extract all invoice entries from this line
                    invoiceMatcher.reset();
                    while (invoiceMatcher.find() && currentRetailer != null) {
                        String invoiceNumber = invoiceMatcher.group(1); // Remove # if present
                        String dateStr = invoiceMatcher.group(2); // dd-mm format
                        String amountStr = invoiceMatcher.group(3);

                        try {
                            Double amount = Double.parseDouble(amountStr);

                            // Parse date (dd-mm format, assume year 2025)
                            String[] dateParts = dateStr.split("-");
                            int day = Integer.parseInt(dateParts[0]);
                            int month = Integer.parseInt(dateParts[1]);
                            LocalDate billDate = LocalDate.of(2025, month, day);

                            LocalDate today = LocalDate.now();

                            // Check if collection data already exists
                            Optional<CollectionData> existingData =
                                collectionDataRepository.findByBillNoAndCollectionRetailerDetailIdAndCollectionDate(
                                    invoiceNumber, currentRetailer.getId(), today);

                            if (existingData.isPresent()) {
                                CollectionData data = existingData.get();
                                data.setBillDate(billDate);
                                data.setBillAmount(amount);
                                collectionDataRepository.save(data);
                            } else {
                                CollectionData collectionData = CollectionData.builder()
                                    .collectionRetailerDetailId(currentRetailer.getId())
                                    .billNo(invoiceNumber)
                                    .billDate(billDate)
                                    .billAmount(amount)
                                    .collectionDate(today)
                                    .build();
                                collectionDataRepository.save(collectionData);
                                collectionDataCreated++;
                            }
                        } catch (Exception e) {
                            log.warn("Error parsing invoice data: {} - {}", invoiceMatcher.group(), e.getMessage());
                        }
                    }
                } else {
                    // This line might be a party name or continuation
                    // Check if line doesn't start with common address prefixes
                    if (!trimmedLine.startsWith("SHOP") &&
                        !trimmedLine.startsWith("UNIT") &&
                        !trimmedLine.startsWith("PLOT") &&
                        !trimmedLine.startsWith("KILLA") &&
                        !trimmedLine.matches(".*Ph\\..*") &&
                        !trimmedLine.matches(".*Mr\\..*")) {

                        // Try to extract party name and total from this line
                        // Format: "PARTY NAME .... TOTAL"
                        // Total is usually a large number at the end
                        String[] tokens = trimmedLine.split("\\s+");

                        // Check if last token is a number (total amount)
                        if (tokens.length > 0) {
                            String lastToken = tokens[tokens.length - 1];
                            try {
                                Double parsedTotal = Double.parseDouble(lastToken);
                                if (parsedTotal > 100) { // Reasonable threshold for total amount
                                    totalAmount = parsedTotal;

                                    // Extract party name (everything except last token)
                                    StringBuilder partyNameBuilder = new StringBuilder();
                                    for (int i = 0; i < tokens.length - 1; i++) {
                                        partyNameBuilder.append(tokens[i]).append(" ");
                                    }
                                    String partyName = partyNameBuilder.toString().trim();

                                    if (!StringUtils.isEmpty(partyName) && partyName.length() > 3) {
                                        // New party detected, try to fetch existing retailer by borrowerBusinessName and lenderId
                                        currentPartyName = partyName;
                                        Optional<CollectionRetailerDetail> existingRetailer =
                                            collectionRetailerDetailRepository.findByBorrowerBusinessNameAndLenderId(partyName, lenderId);
                                        currentRetailer = existingRetailer.orElse(null);
                                        addressBuilder = new StringBuilder();
                                        if (currentRetailer != null) {
                                            log.info("Found existing retailer for party: {} with lenderId: {}, retailerId: {}",
                                                    partyName, lenderId, currentRetailer.getId());
                                        } else {
                                            log.info("Detected new party: {} with total: {}", partyName, totalAmount);
                                        }
                                    }
                                }
                            } catch (NumberFormatException e) {
                                // Not a total amount, might be address continuation
                            }
                        }
                    }
                }
            }

            log.info("AdminService processCollectionPdf completed - Retailers Created: {}, Skipped: {}, Collection Data Created: {}",
                    retailersCreated, retailersSkipped, collectionDataCreated);

            Map<String, Object> result = new HashMap<>();
            result.put("retailersCreated", retailersCreated);
            result.put("retailersSkipped", retailersSkipped);
            result.put("collectionDataCreated", collectionDataCreated);
            result.put("createdEntries", createdEntries);
            return result;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error processing PDF file: {}", e.getMessage(), e);
            throw new ApplicationException("Error processing PDF file: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}