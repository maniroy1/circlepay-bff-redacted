package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.request.SchedulePaymentDto;
import com.tapup.user_bff.dto.request.SendOtpRequest;
import com.tapup.user_bff.dto.request.VerifyOtpRequest;
import com.tapup.user_bff.dto.request.auth.EmailLoginOtpRequest;
import com.tapup.user_bff.dto.request.auth.VerifyEmailLoginOtpRequest;
import com.tapup.user_bff.dto.response.GetUserDetailsResponse;
import com.tapup.user_bff.dto.response.SendOtpResponse;
import com.tapup.user_bff.dto.response.VerifyOtpResponse;
import com.tapup.user_bff.dto.response.auth.EmailLoginOtpResponse;
import com.tapup.user_bff.security.dto.LoginRequest;
import com.tapup.user_bff.service.AuthService;
import com.tapup.user_bff.service.UserService;
import com.tapup.user_bff.utils.DateUtils;
import com.tapup.user_bff.utils.EmailService;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

@RestController
@Slf4j
@RequestMapping("/auth")
public class AuthController {

    private final AuthService authService;
    private final DateUtils dateUtils;
    private final UserService userService;
    private final EmailService emailService;

    @Autowired
    public AuthController(AuthService authService, DateUtils dateUtils,
                          UserService userService, EmailService emailService) {
        this.authService = authService;
        this.dateUtils = dateUtils;
        this.userService = userService;
        this.emailService = emailService;
    }


    @PostMapping("/email/Otp")
    public ResponseEntity sendOtp(@RequestBody EmailLoginOtpRequest request) {
        try {
            log.info("sendOtp controller started with Email : {} ", request.getEmail());
            EmailLoginOtpResponse response =  authService.sendEmailOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Send Email OTP",
                e,
                "production-server-1",
                "Production",
                "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/verify/email/Otp")
    public ResponseEntity verifyOtp(@RequestBody VerifyEmailLoginOtpRequest request) {
        try {
            log.info("Verify Email otp controller started with email : {} ", request.getEmail());
            VerifyOtpResponse response =  authService.verifyEmailOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Verify Email OTP",
                e,
                "production-server-1",
                "Production",
                "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/sendOtp")
    public ResponseEntity sendOtp(@RequestBody SendOtpRequest request) {
        try {
            log.info("sendOtp controller started with phone Number : {} ", request.getPhoneNumber());
            SendOtpResponse response =  authService.sendOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Send Phone OTP",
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
            VerifyOtpResponse response =  authService.verifyOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Verify Phone OTP",
                e,
                "production-server-1",
                "Production",
                "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }


    @PostMapping("/sendOtpTemp")
    public ResponseEntity sendOtpTemp(@RequestBody SendOtpRequest request) {
        try {
            log.info("sendOtp Temp controller started with phone Number : {} ", request.getPhoneNumber());
            SendOtpResponse response =  authService.sendOtpTemp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Send Temp OTP",
                e,
                "production-server-1",
                "Production",
                "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }


//    @PostMapping("/testDate")
//    public ResponseEntity testDate(@RequestBody SchedulePaymentDto request) {
//        log.info("test Date : {} ", request.getPaymentDate());
//        return ResponseEntity.ok(BaseResponse.builder().data(dateUtils.nextScheduleDate(request.getTenor(), request.getPaymentDate())).build());
//    }

    @GetMapping("/getByReference/{reference}")
    public ResponseEntity getUserByReference(@PathVariable("reference") String reference) throws JsonProcessingException {
        try {
            log.info("AuthController get ");
            GetUserDetailsResponse response =  userService.getUserDetailsByReference(reference);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get User By Reference",
                e,
                "production-server-1",
                "Production",
                "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/account/login")
    public ResponseEntity loginRequest(@Valid @RequestBody LoginRequest request) {

        try {
            log.info("admin login controller started with username : {} ", request.getUserName());
            VerifyOtpResponse response =  authService.accountLogin(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Account Login",
                e,
                "production-server-1",
                "Production",
                "AuthController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }


}
