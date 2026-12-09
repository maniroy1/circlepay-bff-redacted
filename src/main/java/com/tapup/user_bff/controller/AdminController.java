package com.tapup.user_bff.controller;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.request.AddUserRequest;
import com.tapup.user_bff.dto.request.LoanActionRequest;
import com.tapup.user_bff.dto.request.RemoveUserRequest;
import com.tapup.user_bff.dto.request.SendOtpRequest;
import com.tapup.user_bff.dto.request.UpdateRemarksRequest;
import com.tapup.user_bff.dto.request.UpsertUserSettingsRequest;
import com.tapup.user_bff.dto.request.VerifyOtpRequest;
import com.tapup.user_bff.dto.response.GetTransactionsResponse;
import com.tapup.user_bff.dto.response.GetUserDetailsResponse;
import com.tapup.user_bff.dto.response.SendOtpResponse;
import com.tapup.user_bff.dto.response.VerifyOtpResponse;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserSettings;
import com.tapup.user_bff.security.security_enum.UserRole;
import com.tapup.user_bff.dto.caas.H3RetailerGroupDto;
import com.tapup.user_bff.service.AdminService;
import com.tapup.user_bff.service.H3Service;
import com.tapup.user_bff.service.UserService;
import com.tapup.user_bff.utils.EmailService;

import jakarta.servlet.http.HttpSession;
import jakarta.servlet.http.HttpServletResponse;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;
@Slf4j
@RestController
@RequestMapping("/businessAccess")
public class AdminController {

    private final AdminService adminService;
    private final UserService userService;
    private final EmailService emailService;
    private final H3Service h3Service;

    @Autowired
    private HttpSession session;

    @Autowired
    public AdminController(AdminService adminService, UserService userService, EmailService emailService, H3Service h3Service) {
        this.adminService = adminService;
        this.userService = userService;
        this.emailService = emailService;
        this.h3Service = h3Service;
    }

    @PostMapping("/sendOtp")
    public ResponseEntity sendOtp(@RequestBody SendOtpRequest request) {
        try {
            log.info("AdminController sendOtp started with phone number: {}", request.getPhoneNumber());
            SendOtpResponse response = adminService.sendOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Admin Send OTP",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @PostMapping("/verifyOtp")
    public ResponseEntity verifyOtp(@RequestBody VerifyOtpRequest request) {
        try {
            log.info("AdminController verifyOtp started with phone number: {}", request.getPhoneNumber());
            VerifyOtpResponse response = adminService.verifyOtp(request);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Admin Verify OTP",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/user-roles/get")
    public ResponseEntity getUserRoles() {
        try {
            log.info("AdminController getUserRoles started");
            List<UserRole> userRoles = Arrays.stream(UserRole.values())
                    .filter(role -> role != UserRole.USER && role != UserRole.MERCHANT && role != UserRole.OWNER && role != UserRole.ADMIN)
                    .collect(Collectors.toList());
            return ResponseEntity.ok(BaseResponse.builder().data(userRoles).build());
        } catch (Exception e) {
            log.error("Error fetching user roles: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get User Roles",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.internalServerError().body("Error fetching user roles");
        }
    }

    @GetMapping("/users/get")
    public ResponseEntity getUsersByOwnerId() {
        try {
            Long userId = (Long) session.getAttribute("id");
            log.info("AdminController getUsersByOwnerId started with userId: {}", userId);
            
            if (userId == null) {
                return ResponseEntity.status(401).body("User not authenticated");
            }

            // Get own user details
            User currentUser = userService.findById(userId);
            List<User> ownedUsers = new ArrayList<>();
            // Combine both lists
            List<GetUserDetailsResponse> userResponses = new ArrayList<>();

            if(currentUser.getIsOwner() != null && currentUser.getIsOwner() == Boolean.TRUE) {
                ownedUsers = userService.findByOwnerId(userId);

                GetUserDetailsResponse currentUserResponse = userService.getUserCoreDetails(currentUser.getPhoneNumber());
                userResponses.add(currentUserResponse);
                // Add owned users to the list
                for (User user : ownedUsers) {
                    GetUserDetailsResponse userResponse = userService.getUserCoreDetails(user.getPhoneNumber());
                    if(userResponse != null && userResponse.getUserDto() != null)
                        userResponses.add(userResponse);
                }
            }
            else if(currentUser.getOwnerId() != null) {
                ownedUsers = userService.findByOwnerId(currentUser.getOwnerId());
                User ownerUser = userService.findById(currentUser.getOwnerId());

                GetUserDetailsResponse currentUserResponse = userService.getUserDetails(ownerUser.getPhoneNumber(), userId);
                userResponses.add(currentUserResponse);
                // Add owned users to the list
                for (User user : ownedUsers) {
                    GetUserDetailsResponse userResponse = userService.getUserDetails(user.getPhoneNumber(), userId);
                    if(userResponse != null && userResponse.getUserDto() != null)
                        userResponses.add(userResponse);
                }

            }

            // Add current user to the list
            if (currentUser != null) {

            }

            log.info("AdminController getUsersByOwnerId found {} total users (including self)", userResponses.size());
            return ResponseEntity.ok(BaseResponse.builder().data(userResponses).build());
        } catch (Exception e) {
            log.error("Error fetching users by ownerId: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Users By Owner",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.internalServerError().body("Error fetching users");
        }
    }

    @GetMapping("/transactions/get")
    public ResponseEntity getTransactions(@RequestParam(required = true) Map<String, String> queryParams) {
        try {
            Long userId = (Long) session.getAttribute("id");
            log.info("AdminController getTransactions user Id : {}, queryParams : {}", userId, queryParams);
            
            if (userId == null) {
                return ResponseEntity.status(401).body("User not authenticated");
            }
            
            GetTransactionsResponse response = adminService.getTransactionsResponse(userId, queryParams);
            return ResponseEntity.ok(BaseResponse.builder().data(response).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Get Transactions",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        }
    }

    @GetMapping("/transactions/download")
    public void downloadTransactions(@RequestParam(required = true) Map<String, String> queryParams, 
                                   HttpServletResponse response) {
        try {
            Long userId = (Long) session.getAttribute("id");
            log.info("AdminController downloadTransactions user Id : {}, queryParams : {}", userId, queryParams);
            
            if (userId == null) {
                response.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }
            
            // Generate Excel file
            ByteArrayInputStream excelStream = adminService.downloadTransactionsAsExcel(userId, queryParams);
            
            // Set response headers for Excel download
            LocalDateTime now = LocalDateTime.now();
            DateTimeFormatter dateTimeFormatter = DateTimeFormatter.ofPattern("dd_MM_yyyy_HH_mm_ss");
            String timestamp = now.format(dateTimeFormatter);
            
            String filename;
            if (queryParams.containsKey("isApproved")) {
                filename = "Pending_Transaction_Report_" + timestamp + ".xlsx";
            } else {
                filename = "Transaction_Report_" + timestamp + ".xlsx";
            }
            
            response.setContentType("application/vnd.openxmlformats-officedocument.spreadsheetml.sheet");
            response.setHeader(HttpHeaders.CONTENT_DISPOSITION, "attachment; filename=\"" + filename + "\"");
            response.setHeader(HttpHeaders.CACHE_CONTROL, "no-cache, no-store, must-revalidate");
            response.setHeader(HttpHeaders.PRAGMA, "no-cache");
            response.setHeader(HttpHeaders.EXPIRES, "0");
            
            // Write Excel data to response
            byte[] buffer = new byte[4096];
            int bytesRead;
            while ((bytesRead = excelStream.read(buffer)) != -1) {
                response.getOutputStream().write(buffer, 0, bytesRead);
            }
            response.getOutputStream().flush();
            
            log.info("AdminController downloadTransactions completed for user: {} with filename: {}", userId, filename);

        } catch (ApplicationException e) {
            log.error("AdminController downloadTransactions error: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Download Transactions",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            response.setStatus(e.getHttpStatus().value());
        } catch (IOException e) {
            log.error("AdminController downloadTransactions IO error: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Download Transactions IO Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        } catch (Exception e) {
            log.error("AdminController downloadTransactions unexpected error: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Download Transactions Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            response.setStatus(HttpServletResponse.SC_INTERNAL_SERVER_ERROR);
        }
    }

    @PostMapping("/updateUserStatus")
    public ResponseEntity updateUserStatus(@RequestParam Long userId, @RequestParam String status) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController updateUserStatus started with userId: {}, status: {}, loggedInUserId: {}", userId, status, loggedInUserId);
            
            if (loggedInUserId == null) {
                return ResponseEntity.status(401).body("User not authenticated");
            }
            
            // Check if trying to update own status
            if (userId.equals(loggedInUserId)) {
                return ResponseEntity.status(400).body("Cannot update your own user status");
            }
            
            // Validate status - only allow specific UserRoles
            UserRole newRole;
            try {
                newRole = UserRole.valueOf(status);
                if (newRole != UserRole.MANAGER && newRole != UserRole.APPROVER && 
                    newRole != UserRole.VIEWER && newRole != UserRole.SALES) {
                    return ResponseEntity.status(400).body("Invalid status. Allowed values: MANAGER, APPROVER, VIEWER, SALES");
                }
            } catch (IllegalArgumentException e) {
                return ResponseEntity.status(400).body("Invalid status. Allowed values: MANAGER, APPROVER, VIEWER, SALES");
            }
            
            adminService.updateUserStatus(userId, newRole);
            return ResponseEntity.ok(BaseResponse.builder().data("User status updated successfully").build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update User Status",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error updating user status: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update User Status Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(500).body("Error updating user status");
        }
    }

    @PostMapping("/user/add")
    public ResponseEntity addUser(@RequestBody AddUserRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController addUser started with request: {}, loggedInUserId: {}", request, loggedInUserId);
            
            if (loggedInUserId == null) {
                return ResponseEntity.status(401).body("User not authenticated");
            }
            
            User newUser = adminService.addUser(request, loggedInUserId);
            return ResponseEntity.ok(BaseResponse.builder().data(newUser).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Add User",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error adding user: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Add User Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(500).body("Error adding user");
        }
    }

    @PostMapping("/settings/upsert")
    public ResponseEntity upsertUserSettings(@RequestBody UpsertUserSettingsRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController upsertUserSettings started with request: {}, loggedInUserId: {}", request, loggedInUserId);
            
            if (loggedInUserId == null) {
                return ResponseEntity.status(401).body("User not authenticated");
            }
            
            UserSettings userSettings = adminService.upsertUserSettings(request, loggedInUserId);
            return ResponseEntity.ok(BaseResponse.builder().data(userSettings).build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upsert User Settings",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error upserting user settings: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Upsert User Settings Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(500).body("Error upserting user settings");
        }
    }

    @PostMapping("/user/remove")
    public ResponseEntity removeUser(@RequestBody RemoveUserRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController removeUser started with request: {}, loggedInUserId: {}", request, loggedInUserId);
            
            if (loggedInUserId == null) {
                return ResponseEntity.status(401).body("User not authenticated");
            }
            
            adminService.removeUser(request, loggedInUserId);
            return ResponseEntity.ok(BaseResponse.builder().data("User removed successfully").build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Remove User",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error removing user: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Remove User Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(500).body("Error removing user");
        }
    }

    @PostMapping("/loan/action")
    public ResponseEntity loanAction(@RequestBody LoanActionRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController loanAction started with request: {}, loggedInUserId: {}", request, loggedInUserId);
            
            if (loggedInUserId == null) {
                return ResponseEntity.status(401).body("User not authenticated");
            }
            
            // Validate action
            if (!"APPROVE".equals(request.getAction()) && !"REJECT".equals(request.getAction())) {
                return ResponseEntity.status(400).body("Invalid action. Allowed values: APPROVE, REJECT");
            }
            
            adminService.processLoanAction(request, loggedInUserId);
            return ResponseEntity.ok(BaseResponse.builder().data("Loan action processed successfully").build());
        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Process Loan Action",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error processing loan action: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Process Loan Action Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(500).body("Error processing loan action");
        }
    }

    @PostMapping("/updateRemarks")
    public ResponseEntity updateRemarks(@RequestBody UpdateRemarksRequest request) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("Admin controller updateRemarks request - loanId: {}, remarks: {}, loggedInUserId: {}", 
                    request.getLoanId(), request.getRemarks(), loggedInUserId);
            
            // Validate request
            if (request.getLoanId() == null) {
                throw new ApplicationException("Loan ID cannot be null", HttpStatus.BAD_REQUEST);
            }
            
            if (StringUtils.isBlank(request.getRemarks())) {
                throw new ApplicationException("Remarks cannot be empty or null", HttpStatus.BAD_REQUEST);
            }
            
            // Delegate to AdminService to handle the business logic
            Loans updatedLoan = adminService.updateLoanRemarks(request.getLoanId(), request.getRemarks(), loggedInUserId);
            
            log.info("Successfully updated remarks for loan ID: {} by admin user: {}", request.getLoanId(), loggedInUserId);
            return ResponseEntity.ok(BaseResponse.builder().data(updatedLoan).build());

        } catch (ApplicationException e) {
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update Loan Remarks",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error updating loan remarks", e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Update Loan Remarks Error",
                e,
                "production-server-1",
                "Production",
                "AdminController"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error updating loan remarks: " + e.getMessage()).build());
        }
    }

    /**
     * Upload and process collection Excel file
     * @param file Excel file containing party names in column A
     * @param lenderId The lender ID to associate with the entries
     * @return Response with created count and list of created entries
     */
    @PostMapping("/processCollectionExcel")
    public ResponseEntity processCollectionExcel(
            @RequestParam("file") MultipartFile file,
            @RequestParam("lenderId") Long lenderId) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController - processCollectionExcel - file: {}, lenderId: {}, loggedInUserId: {}",
                    file.getOriginalFilename(), lenderId, loggedInUserId);

            // Validate file
            if (file.isEmpty()) {
                throw new ApplicationException("Excel file is empty", HttpStatus.BAD_REQUEST);
            }

            // Convert MultipartFile to ByteArrayInputStream
            ByteArrayInputStream excelStream = new ByteArrayInputStream(file.getBytes());

            // Process the Excel file
            Map<String, Object> result = adminService.processCollectionExcel(excelStream, lenderId);

            log.info("AdminController - processCollectionExcel - Success. Created: {}, Skipped: {}",
                    result.get("createdCount"), result.get("skippedCount"));

            return ResponseEntity.ok(BaseResponse.builder().data(result).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in processCollectionExcel", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Process Collection Excel - Application Error",
                    e,
                    "production-server-1",
                    "Production",
                    "AdminController - processCollectionExcel"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error processing collection Excel", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Process Collection Excel - Unexpected Error",
                    e,
                    "production-server-1",
                    "Production",
                    "AdminController - processCollectionExcel"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error processing Excel: " + e.getMessage()).build());
        }
    }

    /**
     * Upload and process collection addresses Excel file
     * @param file Excel file containing invoice numbers in column B and addresses in column A
     * @param lenderId The lender ID to filter collection data
     * @return Response with updated count
     */
    @PostMapping("/processCollectionAddresses")
    public ResponseEntity processCollectionAddresses(
            @RequestParam("file") MultipartFile file,
            @RequestParam("lenderId") Long lenderId) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController - processCollectionAddresses - file: {}, lenderId: {}, loggedInUserId: {}",
                    file.getOriginalFilename(), lenderId, loggedInUserId);

            // Validate file
            if (file.isEmpty()) {
                throw new ApplicationException("Excel file is empty", HttpStatus.BAD_REQUEST);
            }

            // Convert MultipartFile to ByteArrayInputStream
            ByteArrayInputStream excelStream = new ByteArrayInputStream(file.getBytes());

            // Process the Excel file for addresses
            Map<String, Object> result = adminService.processCollectionAddresses(excelStream, lenderId);

            log.info("AdminController - processCollectionAddresses - Success. Updated: {}",
                    result.get("updatedCount"));

            return ResponseEntity.ok(BaseResponse.builder().data(result).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in processCollectionAddresses", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Process Collection Addresses - Application Error",
                    e,
                    "production-server-1",
                    "Production",
                    "AdminController - processCollectionAddresses"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error processing collection addresses", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Process Collection Addresses - Unexpected Error",
                    e,
                    "production-server-1",
                    "Production",
                    "AdminController - processCollectionAddresses"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error processing addresses: " + e.getMessage()).build());
        }
    }

    /**
     * Upload and process collection PDF file
     * @param file PDF file containing party names, addresses, and invoices
     * @param lenderId The lender ID to associate with the entries
     * @return Response with created/updated counts
     */
    @PostMapping("/processCollectionPdf")
    public ResponseEntity processCollectionPdf(
            @RequestParam("file") MultipartFile file,
            @RequestParam("lenderId") Long lenderId) {
        try {
            Long loggedInUserId = (Long) session.getAttribute("id");
            log.info("AdminController - processCollectionPdf - file: {}, lenderId: {}, loggedInUserId: {}",
                    file.getOriginalFilename(), lenderId, loggedInUserId);

            // Validate file
            if (file.isEmpty()) {
                throw new ApplicationException("PDF file is empty", HttpStatus.BAD_REQUEST);
            }

            // Convert MultipartFile to ByteArrayInputStream
            ByteArrayInputStream pdfStream = new ByteArrayInputStream(file.getBytes());

            // Process the PDF file
            Map<String, Object> result = adminService.processCollectionPdf(pdfStream, lenderId);

            log.info("AdminController - processCollectionPdf - Success. Retailers: {}, Collection Data: {}",
                    result.get("retailersCreated"), result.get("collectionDataCreated"));

            return ResponseEntity.ok(BaseResponse.builder().data(result).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in processCollectionPdf", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Process Collection PDF - Application Error",
                    e,
                    "production-server-1",
                    "Production",
                    "AdminController - processCollectionPdf"
            );
            return ResponseEntity.status(e.getHttpStatus()).body(e.getResponseBody());
        } catch (Exception e) {
            log.error("Error processing collection PDF", e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "Process Collection PDF - Unexpected Error",
                    e,
                    "production-server-1",
                    "Production",
                    "AdminController - processCollectionPdf"
            );
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error processing PDF: " + e.getMessage()).build());
        }
    }

    /**
     * One-time script to update H3 indexing for all existing retailers with coordinates
     * @return ResponseEntity with count of updated retailers
     */
    @PostMapping("/h3/batchUpdateIndex")
    public ResponseEntity batchUpdateH3Index() {
        try {
            log.info("AdminController batchUpdateH3Index started");

            int updatedCount = h3Service.batchUpdateAllRetailersH3Index();

            log.info("AdminController batchUpdateH3Index completed - updated {} retailers", updatedCount);
            return ResponseEntity.ok(BaseResponse.builder()
                    .data(Map.of("updatedCount", updatedCount, "message", "H3 indexing completed"))
                    .build());

        } catch (Exception e) {
            log.error("Error in batchUpdateH3Index", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error updating H3 index: " + e.getMessage()).build());
        }
    }

    /**
     * Get retailers grouped by H3 cells for a distributor (lender)
     * Shows clustering and confidence levels
     * @param lenderId Optional lender ID to filter by distributor
     * @return ResponseEntity with list of H3RetailerGroupDto
     */
    @GetMapping("/h3/retailerGroups")
    public ResponseEntity getH3RetailerGroups(@RequestParam(required = false) Long lenderId) {
        try {
            log.info("AdminController getH3RetailerGroups started - lenderId: {}", lenderId);

            List<H3RetailerGroupDto> groups = h3Service.getRetailerGroupsByLender(lenderId);

            log.info("AdminController getH3RetailerGroups completed - found {} groups", groups.size());
            return ResponseEntity.ok(BaseResponse.builder().data(groups).build());

        } catch (Exception e) {
            log.error("Error in getH3RetailerGroups", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error fetching retailer groups: " + e.getMessage()).build());
        }
    }

    /**
     * Get outlier retailers (LOW or NONE confidence) for a distributor
     * These are retailers whose coordinates may be incorrect
     * @param lenderId Optional lender ID to filter by distributor
     * @return ResponseEntity with list of H3RetailerGroupDto containing only outliers
     */
    @GetMapping("/h3/outliers")
    public ResponseEntity getH3Outliers(@RequestParam(required = false) Long lenderId) {
        try {
            log.info("AdminController getH3Outliers started - lenderId: {}", lenderId);

            List<H3RetailerGroupDto> outliers = h3Service.getOutlierRetailersByLender(lenderId);

            log.info("AdminController getH3Outliers completed - found {} outlier groups", outliers.size());
            return ResponseEntity.ok(BaseResponse.builder().data(outliers).build());

        } catch (Exception e) {
            log.error("Error in getH3Outliers", e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR)
                    .body(BaseResponse.builder().data("Error fetching outliers: " + e.getMessage()).build());
        }
    }
}