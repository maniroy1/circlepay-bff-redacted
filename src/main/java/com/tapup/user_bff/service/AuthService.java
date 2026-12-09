package com.tapup.user_bff.service;

import com.tapup.user_bff.app_enum.AuthAction;
import com.tapup.user_bff.app_enum.OtpActionEnum;
import com.tapup.user_bff.app_enum.UserState;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.request.SendOtpRequest;
import com.tapup.user_bff.dto.request.VerifyOtpRequest;
import com.tapup.user_bff.dto.request.auth.EmailLoginOtpRequest;
import com.tapup.user_bff.dto.request.auth.VerifyEmailLoginOtpRequest;
import com.tapup.user_bff.dto.response.SendOtpResponse;
import com.tapup.user_bff.dto.response.VerifyOtpResponse;
import com.tapup.user_bff.dto.response.auth.EmailLoginOtpResponse;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.model.OtpAction;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserAccount;
import com.tapup.user_bff.repository.OtpActionRepository;
import com.tapup.user_bff.repository.UserAccountRepository;
import com.tapup.user_bff.security.dto.LoginRequest;
import com.tapup.user_bff.security.jwt.JwtTokenManager;
import com.tapup.user_bff.security.security_enum.UserRole;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.apache.commons.validator.routines.EmailValidator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.HttpStatus;
import org.springframework.security.authentication.AuthenticationManager;
import org.springframework.security.authentication.UsernamePasswordAuthenticationToken;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;

import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AuthService {

    private final HttpService httpService;
    private final UserService userService;
    private final JwtTokenManager jwtTokenManager;
    private final OtpActionRepository otpActionRepository;
    private final AuthenticationManager authenticationManager;
    private final UserAccountRepository userAccountRepository;
    private final EmailService emailService;
    private final SmsService smsService;

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private HttpSession session;

    @Autowired
    public AuthService(HttpService httpService, UserService userService,
                       JwtTokenManager jwtTokenManager, OtpActionRepository otpActionRepository,
                       AuthenticationManager authenticationManager, UserAccountRepository userAccountRepository,
                       EmailService emailService, SmsService smsService) {
        this.httpService = httpService;
        this.userService = userService;
        this.jwtTokenManager = jwtTokenManager;
        this.otpActionRepository = otpActionRepository;
        this.authenticationManager = authenticationManager;
        this.userAccountRepository = userAccountRepository;
        this.emailService = emailService;
        this.smsService = smsService;
    }

    public EmailLoginOtpResponse sendEmailOtp(EmailLoginOtpRequest request) throws ApplicationException {

        EmailLoginOtpResponse response = new EmailLoginOtpResponse();
        response.setEmail(request.getEmail());
        response.setIsSuccess(Boolean.TRUE);

        if(StringUtils.isEmpty(request.getEmail()) || !isValidEmail(request.getEmail()))
            throw new ApplicationException("Bad Request : invalid email", HttpStatus.BAD_REQUEST);

        Optional<User> optionalUser = userService.findByEmail(request.getEmail());

        if(optionalUser.isEmpty()) {
            return response;
        }

        Random random = new Random();

        String otpValue = String.format("%04d", random.nextInt(10000));

        String name = extractFromLocalPart(request.getEmail());

        Map<String, Object> templateModel = new HashMap<>();
        //templateModel.put("username", name);
        templateModel.put("otpCode", otpValue);

        try {
            emailService.sendEmailWithTemplate(
                    request.getEmail(),
                    "CirclePay OTP",
                    "new-otp-template",
                    templateModel,
                    null,
                    null
            );
        } catch (ApplicationException ex) {
            saveOtpAction(OtpActionEnum.OTP_SENT_FAILED, otpValue, null, request.getEmail());
            response.setIsSuccess(Boolean.FALSE);
        }

        saveOtpAction(OtpActionEnum.OTP_SENT_SUCCESS, otpValue, null, request.getEmail());

        redisTemplate.opsForValue().set(request.getEmail(), otpValue);
        redisTemplate.expire(request.getEmail(), 6000, TimeUnit.SECONDS);

        return response;
    }

    public SendOtpResponse sendOtpTemp(SendOtpRequest request) throws ApplicationException {


        if(request.getPhoneNumber().equals("0000000008")) {
            SendOtpResponse response = new SendOtpResponse();
            response.setPhoneNumber(request.getPhoneNumber());
            response.setIsSuccess(Boolean.TRUE);
            return response;
        }


        SendOtpResponse response = new SendOtpResponse();
        response.setPhoneNumber(request.getPhoneNumber());
        response.setIsSuccess(Boolean.TRUE);
            redisTemplate.opsForValue().set(request.getPhoneNumber(), "REDACTED_OTP");
            redisTemplate.expire(request.getPhoneNumber(), 600, TimeUnit.SECONDS);

        return response;
    }


    public SendOtpResponse sendOtp(SendOtpRequest request) throws ApplicationException {
        log.info("AuthService sendOtp - phoneNumber: {}", request.getPhoneNumber());

        // Generate OTP
        Random random = new Random();
        String otp = String.format("%04d", random.nextInt(10000));

        if(request.getPhoneNumber().equalsIgnoreCase("0000000001")) {
            SendOtpResponse response = new SendOtpResponse();
            response.setPhoneNumber(request.getPhoneNumber());
            response.setIsSuccess(Boolean.TRUE);
            return response;
        }
        // Use SmsService to send OTP
        boolean smsSuccess = smsService.otpSms(request.getPhoneNumber(), otp);

        // Prepare response
        SendOtpResponse response = new SendOtpResponse();
        response.setPhoneNumber(request.getPhoneNumber());
        
        if (smsSuccess) {
            saveOtpAction(OtpActionEnum.OTP_SENT_SUCCESS, otp, request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.TRUE);
            
            // Store OTP in Redis for verification
            redisTemplate.opsForValue().set(request.getPhoneNumber(), otp);
            redisTemplate.expire(request.getPhoneNumber(), 600, TimeUnit.SECONDS);
        } else {
            saveOtpAction(OtpActionEnum.OTP_SENT_FAILED, otp, request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.FALSE);
        }

        return response;
    }

    public VerifyOtpResponse verifyEmailOtp(VerifyEmailLoginOtpRequest request) throws ApplicationException {

        log.info("verify otp session user id : {} ", session.getAttribute("id"));

        if(StringUtils.isEmpty(request.getOtp()))
            throw new ApplicationException("Bad Request : Blank OTP", HttpStatus.BAD_REQUEST);

        if(StringUtils.isEmpty(request.getEmail()))
            throw new ApplicationException("Bad Request : Blank Email", HttpStatus.BAD_REQUEST);

        VerifyOtpResponse response = new VerifyOtpResponse();
        response.setEmail(request.getEmail());

        // handle test login verify otp flow start
        if(request.getEmail().equals("test-login@example.com")) {
            if(request.getOtp().equals("REDACTED_OTP")) {
                response.setIsSuccess(Boolean.TRUE);
                User user = userService.findByEmail(request.getEmail()).get();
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
                        .isBusiness(user.getIsBusiness())
                        .category(user.getCategory())
                        .isVerified(user.getIsVerified())
                        .build();

                response.setUserDto(userDto);

                String token = jwtTokenManager.generateToken(user);
                response.setToken(token);

                saveOtpAction(OtpActionEnum.OTP_VERIFY_SUCCESS, request.getOtp(), null, request.getEmail());
                return response;
            } else {
                response.setIsSuccess(Boolean.FALSE);
                saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), null, request.getEmail());
            }
        }
        // handle test login verify otp flow end

        Object otpObj = redisTemplate.opsForValue().get(request.getEmail());
        if(otpObj == null) {
            saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), null, request.getEmail());
            response.setIsSuccess(Boolean.FALSE);
        } else {

            String otp = (String) otpObj;
            log.info("otp : {} ", otp);

            if(StringUtils.isEmpty(otp) || !otp.equalsIgnoreCase(request.getOtp())) {
                response.setIsSuccess(Boolean.FALSE);
                saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, otp, null, request.getEmail());
            } else {
                response.setIsSuccess(Boolean.TRUE);
                User user = userService.findByEmail(request.getEmail()).get();

                if(user != null) {
                    response.setAuthAction(AuthAction.LOGIN);

//                    if(StringUtils.isEmpty(user.getFirstName())
//                            || StringUtils.isEmpty(user.getLastName())
//                            || StringUtils.isEmpty(user.getEmail())) {
                    if(StringUtils.isEmpty(user.getFirstName())) {
                        response.setUserState(UserState.NEW);
                    } else
                        response.setUserState(UserState.KYC_PARTIALLY_COMPLETE);


                }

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
                        .isBusiness(user.getIsBusiness())
                        .category(user.getCategory())
                        .businessName(user.getBusinessName())
                        .address(user.getAddress())
                        .beneficiaryAccountName(user.getBeneficiaryAccountName())
                        .beneficiaryIfscCode(user.getBeneficiaryIfscCode())
                        .beneficiaryAccountNumber(user.getBeneficiaryAccountNumber())
                        .isVerified(user.getIsVerified())
                        .build();

                response.setUserDto(userDto);

                String token = jwtTokenManager.generateToken(user);
                response.setToken(token);

                saveOtpAction(OtpActionEnum.OTP_VERIFY_SUCCESS, otp, null, request.getEmail());
            }
        }
        return response;
    }

    public VerifyOtpResponse verifyOtp(VerifyOtpRequest request) throws ApplicationException {

        log.info("verify otp session user id : {} ", session.getAttribute("id"));

        if(StringUtils.isEmpty(request.getOtp()))
            throw new ApplicationException("Bad Request : Blank OTP", HttpStatus.BAD_REQUEST);

        if(StringUtils.isEmpty(request.getPhoneNumber()))
            throw new ApplicationException("Bad Request : Blank Phone Number", HttpStatus.BAD_REQUEST);

        VerifyOtpResponse response = new VerifyOtpResponse();
        response.setPhoneNumber(request.getPhoneNumber());

        // handle test login verify otp flow start
        if(request.getPhoneNumber().equals("0000000001")) {
            if(request.getOtp().equals("REDACTED_OTP")) {
                response.setIsSuccess(Boolean.TRUE);
                //User user = userService.findByPhoneNumber("0000000003");
                User user = userService.findByPhoneNumber("0000000002");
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
                        .isVerified(user.getIsVerified())
                        .build();

                response.setUserDto(userDto);

                String token = jwtTokenManager.generateToken(user);
                response.setToken(token);

                saveOtpAction(OtpActionEnum.OTP_VERIFY_SUCCESS, request.getOtp(), request.getPhoneNumber(), null);
                return response;
            } else {
                response.setIsSuccess(Boolean.FALSE);
                saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
            }
        }
        // handle test login verify otp flow end

        Object otpObj = redisTemplate.opsForValue().get(request.getPhoneNumber());
        if(otpObj == null) {
            saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, request.getOtp(), request.getPhoneNumber(), null);
            response.setIsSuccess(Boolean.FALSE);
        } else {

            String otp = (String) otpObj;
            log.info("otp : {} ", otp);

            if(StringUtils.isEmpty(otp) || !otp.equalsIgnoreCase(request.getOtp())) {
                response.setIsSuccess(Boolean.FALSE);
                saveOtpAction(OtpActionEnum.OTP_VERIFY_FAILED, otp, request.getPhoneNumber(), null);
            } else {
                response.setIsSuccess(Boolean.TRUE);
                User user = userService.findByPhoneNumber(response.getPhoneNumber());

                if(user != null) {
                    response.setAuthAction(AuthAction.LOGIN);

//                    if(StringUtils.isEmpty(user.getFirstName())
//                            || StringUtils.isEmpty(user.getLastName())
//                            || StringUtils.isEmpty(user.getEmail())) {
                    if(StringUtils.isEmpty(user.getFirstName())) {
                        response.setUserState(UserState.NEW);
                    } else
                        response.setUserState(UserState.KYC_PARTIALLY_COMPLETE);


                } else {
                    response.setAuthAction(AuthAction.SIGN_UP);
                    response.setUserState(UserState.NEW);

                    user = userService.createUser(request.getPhoneNumber(), null, null);

                }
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
                        .isVerified(user.getIsVerified())
                        .build();

                response.setUserDto(userDto);

                String token = jwtTokenManager.generateToken(user);
                response.setToken(token);

                saveOtpAction(OtpActionEnum.OTP_VERIFY_SUCCESS, otp, request.getPhoneNumber(), null);
            }
        }
        return response;
    }


    public VerifyOtpResponse verifyOtpTemp(VerifyOtpRequest request) throws ApplicationException {

        log.info("verify otp session user id : {} ", session.getAttribute("id"));

        VerifyOtpResponse response = new VerifyOtpResponse();
        response.setPhoneNumber(request.getPhoneNumber());
                response.setIsSuccess(Boolean.TRUE);
                User user = userService.findByPhoneNumber(response.getPhoneNumber());

                if(user != null) {
                    response.setAuthAction(AuthAction.LOGIN);

//                    if(StringUtils.isEmpty(user.getFirstName())
//                            || StringUtils.isEmpty(user.getLastName())
//                            || StringUtils.isEmpty(user.getEmail())) {
                    if(StringUtils.isEmpty(user.getFirstName())) {
                        response.setUserState(UserState.NEW);
                    } else
                        response.setUserState(UserState.KYC_PARTIALLY_COMPLETE);


                } else {
                    response.setAuthAction(AuthAction.SIGN_UP);
                    response.setUserState(UserState.NEW);

                    user = userService.createUser(request.getPhoneNumber(), null, null);

                }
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
                        .isVerified(user.getIsVerified())
                        .build();

                response.setUserDto(userDto);

                String token = jwtTokenManager.generateToken(user);
                response.setToken(token);
        return response;
    }


    public void saveOtpAction(OtpActionEnum otpActionEnum, String otp, String phoneNumber, String email) {
        OtpAction otpAction = OtpAction.builder()
                .otp(otp)
                .phoneNumber(phoneNumber)
                .otpActionEnum(otpActionEnum)
                .email(email)
                .build();
        otpActionRepository.save(otpAction);
    }


    public VerifyOtpResponse accountLogin(LoginRequest request) throws ApplicationException {

        log.info("accountLogin service : {} ", request.getUserName());

        if(StringUtils.isEmpty(request.getUserName()))
            throw new ApplicationException("Bad Request : Blank username", HttpStatus.BAD_REQUEST);

        if(StringUtils.isEmpty(request.getPassword()))
            throw new ApplicationException("Bad Request : Blank password", HttpStatus.BAD_REQUEST);

        VerifyOtpResponse response = new VerifyOtpResponse();

        final String username = request.getUserName();
        final String password = request.getPassword();




        Optional<UserAccount> optionalUserAccount = userAccountRepository.findByUserName(request.getUserName());

        if(optionalUserAccount.isEmpty())
            throw new ApplicationException("Bad Request : Incorrect user details", HttpStatus.BAD_REQUEST);

        UserAccount userAccount = optionalUserAccount.get();

        User user = userService.findById(userAccount.getUserId());


        BCryptPasswordEncoder passwordEncoder = new BCryptPasswordEncoder();

        if (!passwordEncoder.matches(request.getPassword(), userAccount.getPassword())) {
            throw new ApplicationException("Unauthorized: Invalid credentials", HttpStatus.UNAUTHORIZED);
        }

        log.info("username : {} , password : {}  ", request.getUserName(), request.getPassword());

        response.setIsSuccess(Boolean.TRUE);
        response.setPhoneNumber(user.getPhoneNumber());


        if(user != null) {
            response.setAuthAction(AuthAction.LOGIN);

            if(StringUtils.isEmpty(user.getFirstName())) {
                response.setUserState(UserState.NEW);
            } else
                response.setUserState(UserState.KYC_PARTIALLY_COMPLETE);
        }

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
                .isVerified(user.getIsVerified())
                .build();

        response.setUserDto(userDto);

        String token = jwtTokenManager.generateToken(user);
        response.setToken(token);

        return response;
    }

    public static String extractFromLocalPart(String email) {
        if (email == null || !email.contains("@")) {
            return "";
        }
        String localPart = email.split("@")[0];

        localPart = localPart.replace('.', ' ')
                .replace('_', ' ')
                .replace('-', ' ');

        return Arrays.stream(localPart.split("\\s+"))
                .map(word -> word.substring(0, 1).toUpperCase() + word.substring(1).toLowerCase())
                .collect(Collectors.joining(" "))
                .trim();
    }

    public static boolean isValidEmail(String email) {
        EmailValidator validator = EmailValidator.getInstance();
        return validator.isValid(email);
    }

}
