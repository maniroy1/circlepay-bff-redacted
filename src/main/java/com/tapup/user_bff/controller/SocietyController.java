package com.tapup.user_bff.controller;

import com.itextpdf.text.DocumentException;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.configuration.PaginateResponse;
import com.tapup.user_bff.dto.request.user.MapUserQrRequest;
import com.tapup.user_bff.dto.response.admin.SocietyFlatsAdminResponse;
import com.tapup.user_bff.dto.response.admin.SocietyFlatsPaymentsResponse;
import com.tapup.user_bff.model.UserQrMapping;
import com.tapup.user_bff.service.SocietyService;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.util.IOUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.text.ParseException;
import java.util.List;
import java.util.Map;

@RestController
@Slf4j
@RequestMapping("/society/")
public class SocietyController {


    private SocietyService societyService;
    private EmailService emailService;

    @Autowired
    public SocietyController(SocietyService societyService, EmailService emailService) {
        this.societyService = societyService;
        this.emailService = emailService;
    }


    @GetMapping("/details")
    public ResponseEntity getSocietyDetails(@RequestParam(defaultValue = "0") Integer pageNo,
                                            @RequestParam(defaultValue = "20") Integer pageSize,
                                            @RequestParam Map<String, Object> queryParams) {
        try {
            log.info("SocietyController getSocietyDetails request : {}", queryParams);
            PaginateResponse<SocietyFlatsAdminResponse> response =  societyService.getSocietyFlatsDetails(queryParams, pageNo, pageSize);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Society Details",
                e,
                "production-server-1",
                "Production",
                "SocietyController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/payment/details")
    public ResponseEntity getSocietyPaymentDetails(@RequestParam(defaultValue = "0") Integer pageNo,
                                            @RequestParam(defaultValue = "20") Integer pageSize,
                                            @RequestParam Map<String, Object> queryParams) {
        try {
            log.info("SocietyController getSocietyPaymentDetails request : {}", queryParams);
            PaginateResponse<SocietyFlatsPaymentsResponse> response =  societyService.getSocietyFlatsPaymentDetails(queryParams, pageNo, pageSize);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Society Payment Details",
                e,
                "production-server-1",
                "Production",
                "SocietyController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }


    @GetMapping(value = "/payment/download", produces = "application/octet-stream")
    public ResponseEntity<byte[]> downloadPaymentReport(@RequestParam Map<String, Object> queryParams,
                               HttpServletResponse response) {
        log.info("SocietyController download payment report controller. {} ", queryParams);
        try {
            ByteArrayInputStream stream =  societyService.downloadFlatsPaymentDetails(queryParams);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=payments-report.xlsx")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(stream.readAllBytes());

        } catch (ApplicationException | IOException e) {
            log.error("Error occurred in payment report download ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Download Payment Report",
                e,
                "production-server-1",
                "Production",
                "SocietyController"
            );
            throw new RuntimeException(e);
        }
    }

    @GetMapping(value = "/residents/download", produces = "application/octet-stream")
    public ResponseEntity<byte[]> downloadResidentsReport(@RequestParam Map<String, Object> queryParams) {
        log.info("SocietyController download residents report controller... {} ", queryParams);
        try {
            ByteArrayInputStream stream =  societyService.downloadSocietyFlatsDetails(queryParams);

            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=residents-report.xlsx")
                    .contentType(MediaType.APPLICATION_OCTET_STREAM)
                    .body(stream.readAllBytes());

        } catch (ApplicationException e) {
            log.error("Error occurred ", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Download Residents Report",
                e,
                "production-server-1",
                "Production",
                "SocietyController"
            );
            throw new RuntimeException(e);
        }
    }

    @GetMapping("/blocks/list")
    public ResponseEntity listOfBlocks(@RequestParam(defaultValue = "0") Long adminId) {
        try {
            log.info("SocietyController listOfBlocks request : {}", adminId);
            List<String> response =  societyService.findListOfBlocksByAdminId(adminId);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "List Blocks",
                e,
                "production-server-1",
                "Production",
                "SocietyController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/download-receipt")
    public ResponseEntity<byte[]> downloadReceipt(@RequestParam(required = true) Long paymentId) {
        try {
            return ResponseEntity.ok()
                    .header(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=receipt.pdf")
                    .contentType(MediaType.APPLICATION_PDF)
                    .body(societyService.generateInvoicePdf(paymentId));
        } catch (DocumentException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Download Receipt",
                e,
                "production-server-1",
                "Production",
                "SocietyController"
            );
            throw new RuntimeException(e);
        }
    }

}
