package com.tapup.user_bff.controller;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.request.NachConnectRequest;
import com.tapup.user_bff.dto.request.ScheduleRequest;
import com.tapup.user_bff.dto.response.ScheduleResponse;
import com.tapup.user_bff.model.Nach;
import com.tapup.user_bff.service.NachService;
import com.tapup.user_bff.utils.EmailService;
import org.apache.commons.lang3.StringUtils;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.web.bind.annotation.*;

import java.text.ParseException;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import static com.tapup.user_bff.constants.ApplicationConstant.INTERNAL_ERROR_MESSAGE;

@Slf4j
@RestController
@RequestMapping("/nach")
public class NachController {

    private final NachService nachService;
    private final ObjectMapper objectMapper;
    private final EmailService emailService;

    @Autowired
    private HttpSession session;

    @Value("${enable.partner}")
    private String enabledPartner;

    @Autowired
    public NachController(NachService nachService, ObjectMapper objectMapper, EmailService emailService) {
        this.nachService = nachService;
        this.objectMapper = objectMapper;
        this.emailService = emailService;
    }

    /**
     * Get Nach by ID
     * @param nachId the Nach ID
     * @return ResponseEntity with Nach data
     */
    @GetMapping("/{nachId}")
    public ResponseEntity getNachById(@PathVariable Long nachId) {
        try {
            log.info("Getting Nach by ID: {}", nachId);
            Optional<Nach> nach = nachService.getNachById(nachId);
            
            if (nach.isEmpty()) {
                return ResponseEntity.status(HttpStatus.NOT_FOUND)
                    .body("Nach not found");
            }
            
            return ResponseEntity.ok(BaseResponse.builder().data(nach.get()).build());
        } catch (Exception e) {
            log.error("Error getting Nach by ID: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    /**
     * Get Nach list with parameters
     * @param params request parameters
     * @return ResponseEntity with Nach list
     */
    @GetMapping("/list")
    public ResponseEntity getNachList(@RequestParam Map<String, String> params) {
        try {
            Long userId = (Long) session.getAttribute("id");
            if (userId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not authenticated");
            }

            log.info("Getting Nach list for user ID: {}", userId);
            List<Nach> nachList = nachService.getNachByParams(userId, params);
            
            return ResponseEntity.ok(BaseResponse.builder().data(nachList).build());
        } catch (Exception e) {
            log.error("Error getting Nach list: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    /**
     * Create new Nach schedule
     * @param request the Schedule request
     * @return ResponseEntity with schedule response
     */
    @PostMapping("/createNachSchedule")
    public ResponseEntity createNachSchedule(@RequestBody ScheduleRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            if (loggedInUserId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not authenticated");
            }

            String requestJson = objectMapper.writeValueAsString(request);
            log.info("createNachSchedule controller started with request: {}", requestJson);

            // Set default action for Nach if not provided
            if (StringUtils.isEmpty(request.getAction())) {
                request.setAction("pay");
            }

            // Call NachService to create Nach schedule
            ScheduleResponse response = nachService.createNachSchedule(request, loggedInUserId);

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            log.error("createNachSchedule Error : ", e);
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (ParseException | JsonProcessingException e) {
            log.error("createNachSchedule Error : ", e);
            return ResponseEntity.status(500).body(INTERNAL_ERROR_MESSAGE);
        }
    }

    /**
     * Initiate Cashfree Nach Setup
     * @param request the Nach Connect request
     * @return ResponseEntity with schedule response
     */
    @PostMapping("/setup")
    public ResponseEntity initiateCashfreeNachSetup(@RequestBody NachConnectRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");

            if (loggedInUserId == null) {
                return ResponseEntity.status(HttpStatus.UNAUTHORIZED).body("User not authenticated");
            }

            String requestJson = objectMapper.writeValueAsString(request);
            log.info("initiateCashfreeNachSetup controller started with request: {}", requestJson);

            // Call NachService to initiate Nach setup
            ScheduleResponse response = nachService.initiateCashfreeNachSetup(request, loggedInUserId);

            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error in initiateCashfreeNachSetup: {}", e.getMessage());
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(e.getMessage());
        }
    }

    @GetMapping(value = "/redirect", produces = MediaType.TEXT_HTML_VALUE)
    @ResponseBody
    public String redirectToBank() {
        try {
            Long loggedInUserId = 62L;

            if (loggedInUserId == null) {
                return generateErrorHtml("User not authenticated");
            }

            log.info("Generating eNACH redirect for user: {}", loggedInUserId);

            NachConnectRequest request = NachConnectRequest.builder()
                    .requestType("link")
                    .build();
            // Call NachService to get Nach setup response
            ScheduleResponse response = nachService.initiateCashfreeNachSetup(request, loggedInUserId);

            // Check if we have NPCI payload for redirect
            if (response.getNpciPayload() != null) {
                // Log the XML payload for debugging
                log.info("NPCI Payload - AuthMode: {}", response.getNpciPayload().getAuthMode());
                log.info("NPCI Payload - BankID: {}", response.getNpciPayload().getBankId());
                log.info("NPCI Payload - CheckSumVal (FULL): {}", 
                    response.getNpciPayload().getCheckSumVal() != null ? 
                    response.getNpciPayload().getCheckSumVal() : "null");
                log.info("NPCI Payload - MandateReqDoc (FULL XML ENCODED): {}", 
                    response.getNpciPayload().getMandateReqDoc() != null ? 
                    response.getNpciPayload().getMandateReqDoc() : "null");
                
//                String unescapedXml = unescapeHtml(response.getNpciPayload().getMandateReqDoc());
//                log.info("NPCI Payload - MandateReqDoc (FULL XML DECODED): {}", unescapedXml);

                return generateRedirectHtml(response);
            } else {
                return generateErrorHtml("Unable to generate redirect - missing NPCI data");
            }

        } catch (Exception e) {
            log.error("Error generating eNACH redirect: {}", e.getMessage());
            return generateErrorHtml("Error: " + e.getMessage());
        }
    }

    private String generateRedirectHtml(ScheduleResponse response) {
        return String.format("""
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>Redirecting to Bank Authorization...</title>
                <style>
                    body {
                        font-family: Arial, sans-serif;
                        text-align: center;
                        padding: 50px;
                        background-color: #f5f5f5;
                    }
                    .container {
                        background-color: white;
                        padding: 30px;
                        border-radius: 10px;
                        box-shadow: 0 2px 10px rgba(0,0,0,0.1);
                        max-width: 500px;
                        margin: 0 auto;
                    }
                    .loader {
                        border: 4px solid #f3f3f3;
                        border-top: 4px solid #3498db;
                        border-radius: 50%%;
                        width: 50px;
                        height: 50px;
                        animation: spin 1s linear infinite;
                        margin: 20px auto;
                    }
                    @keyframes spin {
                        0%% { transform: rotate(0deg); }
                        100%% { transform: rotate(360deg); }
                    }
                    .info {
                        background-color: #e7f3ff;
                        padding: 15px;
                        border-radius: 5px;
                        margin: 20px 0;
                        font-size: 14px;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <h2>🏦 Bank Authorization Required</h2>
                    <div class="loader"></div>
                    <p>Please wait while we redirect you to your bank for eNACH mandate authorization...</p>
                    
                    <div class="info">
                        <strong>Payment Details:</strong><br>
                        CF Payment ID: %s<br>
                        Status: %s<br>
                        Bank: %s
                    </div>
                    
                    <p><small>You will be redirected automatically in 3 seconds...</small></p>
                </div>
                
                <form id="npciForm" action="https://enach.npci.org.in/onmags/sendRequest" method="POST" enctype="application/x-www-form-urlencoded" style="display: none;">
                    <input type="hidden" name="AuthMode" value="%s">
                    <input type="hidden" name="BankID" value="%s">
                    <input type="hidden" name="CheckSumVal" value="%s">
                    <input type="hidden" name="MandateReqDoc" value='%s'>
                    <input type="hidden" name="MerchantID" value='%s'>
                    <input type="hidden" name="SPID" value='%s'>
                </form>
                
                <script>
                    console.log('Preparing to redirect to NPCI for eNACH authorization...');
                    
                    // Auto-submit the form after 3 seconds
                    setTimeout(function() {
                        console.log('Redirecting to NPCI...');
                        document.getElementById('npciForm').submit();
                    }, 3000);
                    
                    // Show manual redirect button after 5 seconds if auto-redirect fails
                    setTimeout(function() {
                        document.querySelector('.container').innerHTML += 
                            '<br><button onclick="document.getElementById(\\'npciForm\\').submit()" style="background-color: #4CAF50; color: white; padding: 10px 20px; border: none; border-radius: 5px; cursor: pointer;">Click here if not redirected automatically</button>';
                    }, 5000);
                </script>
            </body>
            </html>
            """, 
            response.getCfPaymentId() != null ? response.getCfPaymentId() : "N/A",
            response.getPaymentStatus() != null ? response.getPaymentStatus() : "N/A",
            response.getNpciPayload() != null ? response.getNpciPayload().getBankId() : "N/A",
            response.getNpciPayload() != null ? escapeHtml(response.getNpciPayload().getAuthMode()) : "",
            response.getNpciPayload() != null ? escapeHtml(response.getNpciPayload().getBankId()) : "",
            response.getNpciPayload() != null ? escapeHtml(response.getNpciPayload().getCheckSumVal()) : "",
            response.getNpciPayload() != null ? unescapeHtml(response.getNpciPayload().getMandateReqDoc()) : "",
                response.getNpciPayload() != null ? unescapeHtml(response.getNpciPayload().getMerchantID()) : "",
                response.getNpciPayload() != null ? unescapeHtml(response.getNpciPayload().getSpid()) : ""
        );
    }

    private String generateErrorHtml(String errorMessage) {
        return String.format("""
            <!DOCTYPE html>
            <html lang="en">
            <head>
                <meta charset="UTF-8">
                <meta name="viewport" content="width=device-width, initial-scale=1.0">
                <title>eNACH Setup Error</title>
                <style>
                    body {
                        font-family: Arial, sans-serif;
                        text-align: center;
                        padding: 50px;
                        background-color: #f5f5f5;
                    }
                    .container {
                        background-color: white;
                        padding: 30px;
                        border-radius: 10px;
                        box-shadow: 0 2px 10px rgba(0,0,0,0.1);
                        max-width: 500px;
                        margin: 0 auto;
                    }
                    .error {
                        color: #d32f2f;
                        background-color: #ffebee;
                        padding: 15px;
                        border-radius: 5px;
                        margin: 20px 0;
                    }
                </style>
            </head>
            <body>
                <div class="container">
                    <h2>❌ eNACH Setup Error</h2>
                    <div class="error">
                        %s
                    </div>
                    <p>Please try again or contact support if the issue persists.</p>
                </div>
            </body>
            </html>
            """, errorMessage);
    }

    private String escapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&", "&amp;")
                   .replace("<", "&lt;")
                   .replace(">", "&gt;")
                   .replace("\"", "&quot;")
                   .replace("'", "&#x27;");
    }

    private String unescapeHtml(String input) {
        if (input == null) return "";
        return input.replace("&lt;", "<")
                   .replace("&gt;", ">")
                   .replace("&quot;", "\"")
                   .replace("&#x27;", "'")
                   .replace("&amp;", "&");
    }

}