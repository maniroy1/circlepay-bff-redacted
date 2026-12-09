package com.tapup.user_bff.controller;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.dto.caas.AgentCheckinDto;
import com.tapup.user_bff.dto.caas.AgentCheckinRequest;
import com.tapup.user_bff.dto.caas.AgentRemarksDto;
import com.tapup.user_bff.dto.caas.CollectionLedgerDto;
import com.tapup.user_bff.dto.caas.CollectionRetailerDetailDto;
import com.tapup.user_bff.dto.caas.CreateAgentRemarksRequest;
import com.tapup.user_bff.dto.caas.CreateCollectionLedgerRequest;
import com.tapup.user_bff.dto.caas.UpdateRetailerDetailRequest;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.model.caas.AgentCheckin;
import com.tapup.user_bff.model.caas.CollectionLedger;
import com.tapup.user_bff.service.AgentService;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

@RestController
@Slf4j
@RequestMapping("/agent")
public class AgentController {

    private final AgentService agentService;
    private final EmailService emailService;

    @Autowired
    private HttpSession session;

    @Autowired
    public AgentController(AgentService agentService, EmailService emailService) {
        this.agentService = agentService;
        this.emailService = emailService;
    }

    /**
     * Get list of lenders who have collections for today
     * @return ResponseEntity with list of UserDto objects
     */
    @GetMapping("/getTodayCollections")
    public ResponseEntity getTodayCollections() {
        try {
            log.info("AgentController getTodayCollections started");

            List<UserDto> userDtos = agentService.getTodayCollections();

            log.info("AgentController getTodayCollections completed - returning {} lenders", userDtos.size());
            return ResponseEntity.ok(BaseResponse.builder().data(userDtos).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in getTodayCollections: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getTodayCollections",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in getTodayCollections: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getTodayCollections",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Get paginated list of retailers with collections for today
     * @param pageNumber Page number (default: 0)
     * @param pageSize Page size (default: 10)
     * @return ResponseEntity with Page of CollectionRetailerDetailDto objects
     */
    @GetMapping("/getRetailersWithTodayCollections")
    public ResponseEntity getRetailersWithTodayCollections(
            @RequestParam(required = false) Boolean isCompleted,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        try {
            log.info("AgentController getRetailersWithTodayCollections started - isCompleted: {}, pageNumber: {}, pageSize: {}",
                    isCompleted, pageNumber, pageSize);

            Page<CollectionRetailerDetailDto> retailerPage =
                agentService.getRetailersWithTodayCollections(isCompleted, pageNumber, pageSize);

            log.info("AgentController getRetailersWithTodayCollections completed - returning {} retailers",
                    retailerPage.getNumberOfElements());
            return ResponseEntity.ok(BaseResponse.builder().data(retailerPage).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in getRetailersWithTodayCollections: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getRetailersWithTodayCollections",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in getRetailersWithTodayCollections: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getRetailersWithTodayCollections",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Create collection ledger entry
     * @param request Collection ledger request
     * @return ResponseEntity with created CollectionLedger
     */
    @PostMapping("/createCollectionLedger")
    public ResponseEntity createCollectionLedger(
            @RequestBody CreateCollectionLedgerRequest request) {
        try {

            Long agentId = (Long) session.getAttribute("id");

            log.info("AgentController createCollectionLedger started - agentId: {}, collectionRetailerDetailId: {}",
                    agentId, request.getCollectionRetailerDetailId());

            CollectionLedger collectionLedger = agentService.createCollectionLedger(request, agentId);

            log.info("AgentController createCollectionLedger completed - ledger ID: {}", collectionLedger.getId());
            return ResponseEntity.ok(BaseResponse.builder().data(collectionLedger).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in createCollectionLedger: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent createCollectionLedger",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in createCollectionLedger: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent createCollectionLedger",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Upload collection ledger document to S3
     * @param file Document file to upload
     * @param collectionLedgerId Collection ledger ID
     * @return ResponseEntity with updated CollectionLedger
     */
    @PostMapping("/uploadCollectionLedgerDocument")
    public ResponseEntity uploadCollectionLedgerDocument(
            @RequestParam("file") MultipartFile file,
            @RequestParam Long collectionLedgerId) {
        try {
            log.info("AgentController uploadCollectionLedgerDocument started - collectionLedgerId: {}, fileName: {}",
                    collectionLedgerId, file.getOriginalFilename());

            CollectionLedger collectionLedger = agentService.uploadCollectionLedgerDocument(file, collectionLedgerId);

            log.info("AgentController uploadCollectionLedgerDocument completed - ledger ID: {}, documentUrl: {}",
                    collectionLedger.getId(), collectionLedger.getDocumentUrl());
            return ResponseEntity.ok(BaseResponse.builder().data(collectionLedger).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in uploadCollectionLedgerDocument: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent uploadCollectionLedgerDocument",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in uploadCollectionLedgerDocument: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent uploadCollectionLedgerDocument",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Get paginated list of collection ledgers with optional filters
     * @param collectionRetailerDetailId Optional filter by collection retailer detail ID
     * @param agentId Optional filter by agent ID
     * @param pageNumber Page number (default: 0)
     * @param pageSize Page size (default: 10)
     * @return ResponseEntity with Page of CollectionLedgerDto objects
     */
    @GetMapping("/getCollectionLedgers")
    public ResponseEntity getCollectionLedgers(
            @RequestParam(required = false) Long collectionRetailerDetailId,
            @RequestParam(required = false) Long agentId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        try {
            log.info("AgentController getCollectionLedgers started - collectionRetailerDetailId: {}, agentId: {}, pageNumber: {}, pageSize: {}",
                    collectionRetailerDetailId, agentId, pageNumber, pageSize);

            Page<CollectionLedgerDto> ledgerPage = agentService.getCollectionLedgers(
                    collectionRetailerDetailId, agentId, pageNumber, pageSize);

            log.info("AgentController getCollectionLedgers completed - returning {} ledgers",
                    ledgerPage.getNumberOfElements());
            return ResponseEntity.ok(BaseResponse.builder().data(ledgerPage).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in getCollectionLedgers: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getCollectionLedgers",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in getCollectionLedgers: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getCollectionLedgers",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Agent check-in at collection retailer location
     * @param request Agent check-in request
     * @return ResponseEntity with created AgentCheckin
     */
    @PostMapping("/agentCheckin")
    public ResponseEntity agentCheckin(
            @RequestBody AgentCheckinRequest request) {
        try {

            Long agentId = (Long) session.getAttribute("id");

            log.info("AgentController agentCheckin started - agentId: {}, collectionRetailerDetailId: {}, location: ({}, {})",
                    agentId, request.getCollectionRetailerDetailId(), request.getLatitude(), request.getLongitude());

            AgentCheckin agentCheckin = agentService.createAgentCheckin(request, agentId);

            log.info("AgentController agentCheckin completed - checkin ID: {}", agentCheckin.getId());
            return ResponseEntity.ok(BaseResponse.builder().data(agentCheckin).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in agentCheckin: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent agentCheckin",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in agentCheckin: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent agentCheckin",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Create agent remarks for a collection retailer
     * @param request Agent remarks request containing collectionRetailerDetailId and remarks
     * @return ResponseEntity with created AgentRemarksDto
     */
    @PostMapping("/createAgentRemarks")
    public ResponseEntity createAgentRemarks(
            @RequestBody CreateAgentRemarksRequest request) {
        try {

            Long agentId = (Long) session.getAttribute("id");

            log.info("AgentController createAgentRemarks started - agentId: {}, collectionRetailerDetailId: {}",
                    agentId, request.getCollectionRetailerDetailId());

            AgentRemarksDto agentRemarksDto = agentService.createAgentRemarks(request, agentId);

            log.info("AgentController createAgentRemarks completed - remarks ID: {}", agentRemarksDto.getId());
            return ResponseEntity.ok(BaseResponse.builder().data(agentRemarksDto).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in createAgentRemarks: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent createAgentRemarks",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in createAgentRemarks: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent createAgentRemarks",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Get paginated list of agent remarks for a collection retailer detail
     * @param collectionRetailerDetailId The collection retailer detail ID
     * @param pageNumber Page number (default: 0)
     * @param pageSize Page size (default: 10)
     * @return ResponseEntity with Page of AgentRemarksDto objects
     */
    @GetMapping("/getAgentRemarks")
    public ResponseEntity getAgentRemarks(
            @RequestParam Long collectionRetailerDetailId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        try {
            log.info("AgentController getAgentRemarks started - collectionRetailerDetailId: {}, pageNumber: {}, pageSize: {}",
                    collectionRetailerDetailId, pageNumber, pageSize);

            Page<AgentRemarksDto> remarksPage = agentService.getAgentRemarksByRetailerId(collectionRetailerDetailId, pageNumber, pageSize);

            log.info("AgentController getAgentRemarks completed - returning {} remarks", remarksPage.getNumberOfElements());
            return ResponseEntity.ok(BaseResponse.builder().data(remarksPage).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in getAgentRemarks: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getAgentRemarks",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in getAgentRemarks: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getAgentRemarks",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Get paginated list of agent checkins for the logged-in agent
     * @param pageNumber Page number (default: 0)
     * @param pageSize Page size (default: 10)
     * @return ResponseEntity with Page of AgentCheckinDto objects
     */
    @GetMapping("/getAgentCheckins")
    public ResponseEntity getAgentCheckins(
            @RequestParam(required = false) Long collectionRetailerDetailId,
            @RequestParam(defaultValue = "0") int pageNumber,
            @RequestParam(defaultValue = "10") int pageSize) {
        try {
            Long agentId = (Long) session.getAttribute("id");

            log.info("AgentController getAgentCheckins started - agentId: {}, collectionRetailerDetailId: {}, pageNumber: {}, pageSize: {}",
                    agentId, collectionRetailerDetailId, pageNumber, pageSize);

            Page<AgentCheckinDto> checkinPage = agentService.getAgentCheckins(agentId, collectionRetailerDetailId, pageNumber, pageSize);

            log.info("AgentController getAgentCheckins completed - returning {} checkins", checkinPage.getNumberOfElements());
            return ResponseEntity.ok(BaseResponse.builder().data(checkinPage).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in getAgentCheckins: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getAgentCheckins",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in getAgentCheckins: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent getAgentCheckins",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Update borrower owner phone number for a collection retailer detail
     * @param collectionRetailerDetailId The collection retailer detail ID
     * @param borrowerOwnerPhoneNumber The new phone number to set
     * @return ResponseEntity with true if update was successful
     */
    @PostMapping("/updateBorrowerOwnerPhoneNumber")
    public ResponseEntity updateBorrowerOwnerPhoneNumber(
            @RequestParam Long collectionRetailerDetailId,
            @RequestParam String borrowerOwnerPhoneNumber) {
        try {
            log.info("AgentController updateBorrowerOwnerPhoneNumber started - collectionRetailerDetailId: {}, borrowerOwnerPhoneNumber: {}",
                    collectionRetailerDetailId, borrowerOwnerPhoneNumber);

            Boolean result = agentService.updateBorrowerOwnerPhoneNumber(collectionRetailerDetailId, borrowerOwnerPhoneNumber);

            log.info("AgentController updateBorrowerOwnerPhoneNumber completed - result: {}", result);
            return ResponseEntity.ok(BaseResponse.builder().data(result).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in updateBorrowerOwnerPhoneNumber: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent updateBorrowerOwnerPhoneNumber",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in updateBorrowerOwnerPhoneNumber: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent updateBorrowerOwnerPhoneNumber",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }

    /**
     * Get list of remarks options for the app UI
     * @return ResponseEntity with list of remarks options
     */
    @GetMapping("/getRemarksOptionList")
    public ResponseEntity getRemarksOptionList() {
        log.info("AgentController getRemarksOptionList called");

        List<String> remarksOptions = List.of(
                "Payment to medical salesman",
                "Pending bill not adjusted",
                "Will pay later - Reschedule appointment with remarks",
                "Not due right now",
                "Shop closed",
                "Owner not available"
        );

        return ResponseEntity.ok(BaseResponse.builder().data(remarksOptions).build());
    }

    /**
     * Update collection retailer detail with latitude, longitude, and address
     * Only updates fields that are not null in the request
     * @param request The update request containing collectionRetailerDetailId and optional fields
     * @return ResponseEntity with true if update was successful
     */
    @PostMapping("/updateRetailerDetail")
    public ResponseEntity updateRetailerDetail(
            @RequestBody UpdateRetailerDetailRequest request) {
        try {
            log.info("AgentController updateRetailerDetail started - collectionRetailerDetailId: {}",
                    request.getCollectionRetailerDetailId());

            Boolean result = agentService.updateRetailerDetail(request);

            log.info("AgentController updateRetailerDetail completed - result: {}", result);
            return ResponseEntity.ok(BaseResponse.builder().data(result).build());

        } catch (ApplicationException e) {
            log.error("ApplicationException in updateRetailerDetail: {}", e.getMessage());
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent updateRetailerDetail",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(e.getHttpStatus())
                    .body(BaseResponse.builder().data(e.getMessage()).build());
        } catch (Exception e) {
            log.error("Exception in updateRetailerDetail: {}", e.getMessage(), e);
            emailService.sendErrorNotification(
                "ops@example.com",
                "Agent updateRetailerDetail",
                e,
                "production-server-1",
                "Production",
                "AgentController"
            );
            return ResponseEntity.status(500)
                    .body(BaseResponse.builder().data("Internal server error: " + e.getMessage()).build());
        }
    }
}