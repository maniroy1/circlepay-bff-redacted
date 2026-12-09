package com.tapup.user_bff.service;

import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.dto.caas.AgentCheckinDto;
import com.tapup.user_bff.dto.caas.AgentCheckinRequest;
import com.tapup.user_bff.dto.caas.AgentRemarksDto;
import com.tapup.user_bff.dto.caas.CollectionDataDto;
import com.tapup.user_bff.dto.caas.CollectionLedgerDto;
import com.tapup.user_bff.dto.caas.CollectionRetailerDetailDto;
import com.tapup.user_bff.dto.caas.CreateAgentRemarksRequest;
import com.tapup.user_bff.dto.caas.CreateCollectionLedgerRequest;
import com.tapup.user_bff.dto.caas.UpdateRetailerDetailRequest;
import com.tapup.user_bff.dto.user.UserDto;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.caas.AgentCheckin;
import com.tapup.user_bff.model.caas.AgentRemarks;
import com.tapup.user_bff.model.caas.CollectionData;
import com.tapup.user_bff.model.caas.CollectionLedger;
import com.tapup.user_bff.model.caas.CollectionRetailerDetail;
import com.tapup.user_bff.repository.AgentCheckinRepository;
import com.tapup.user_bff.repository.AgentRemarksRepository;
import com.tapup.user_bff.repository.CollectionDataRepository;
import com.tapup.user_bff.repository.CollectionLedgerRepository;
import com.tapup.user_bff.repository.CollectionRetailerDetailRepository;
import com.tapup.user_bff.utils.EmailService;
import jakarta.servlet.http.HttpSession;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageImpl;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.time.LocalDate;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Service
public class AgentService {

    private final CollectionDataRepository collectionDataRepository;
    private final CollectionRetailerDetailRepository collectionRetailerDetailRepository;
    private final CollectionLedgerRepository collectionLedgerRepository;
    private final AgentCheckinRepository agentCheckinRepository;
    private final AgentRemarksRepository agentRemarksRepository;
    private final UserService userService;
    private final S3Service s3Service;
    private final H3Service h3Service;
    private final EmailService emailService;

    @Autowired
    private HttpSession httpSession;

    @Autowired
    public AgentService(CollectionDataRepository collectionDataRepository,
                        CollectionRetailerDetailRepository collectionRetailerDetailRepository,
                        CollectionLedgerRepository collectionLedgerRepository,
                        AgentCheckinRepository agentCheckinRepository,
                        AgentRemarksRepository agentRemarksRepository,
                        UserService userService,
                        S3Service s3Service,
                        H3Service h3Service,
                        EmailService emailService) {
        this.collectionDataRepository = collectionDataRepository;
        this.collectionRetailerDetailRepository = collectionRetailerDetailRepository;
        this.collectionLedgerRepository = collectionLedgerRepository;
        this.agentCheckinRepository = agentCheckinRepository;
        this.agentRemarksRepository = agentRemarksRepository;
        this.userService = userService;
        this.s3Service = s3Service;
        this.h3Service = h3Service;
        this.emailService = emailService;
    }

    /**
     * Get list of lenders who have collections for today
     * @return List of UserDto objects
     * @throws ApplicationException if processing fails
     */
    public List<UserDto> getTodayCollections() throws ApplicationException {
        log.info("AgentService getTodayCollections started");

        try {
            LocalDate today = LocalDate.now();

            // Fetch distinct lenderIds for today's collectionDate
            List<Long> lenderIds = collectionDataRepository.findDistinctLenderIdsByCollectionDate(today);
            log.info("Found {} unique lenders with collections for today: {}", lenderIds.size(), today);

            // Filter out null lenderIds
            lenderIds = lenderIds.stream()
                    .filter(Objects::nonNull)
                    .toList();

            log.info("After filtering nulls: {} unique lenders", lenderIds.size());

            List<UserDto> userDtos = new ArrayList<>();

            // Create UserDto for each lenderId
            for (Long lenderId : lenderIds) {
                if (lenderId == null) {
                    log.warn("Skipping null lenderId");
                    continue;
                }

                User user = userService.findById(lenderId);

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
                            .isVerified(user.getIsVerified())
                            .businessName(user.getBusinessName())
                            .address(user.getAddress())
                            .beneficiaryAccountName(user.getBeneficiaryAccountName())
                            .beneficiaryAccountNumber(user.getBeneficiaryAccountNumber())
                            .beneficiaryIfscCode(user.getBeneficiaryIfscCode())
                            .beneficiaryBankName(user.getBeneficiaryBankName())
                            .isBusiness(user.getIsBusiness())
                            .category(user.getCategory())
                            .build();

                    userDtos.add(userDto);
                    log.info("Added UserDto for lenderId: {}, name: {} {}",
                            lenderId, user.getFirstName(), user.getLastName());
                } else {
                    log.warn("User not found for lenderId: {}", lenderId);
                }
            }

            log.info("AgentService getTodayCollections completed - returning {} UserDto objects", userDtos.size());
            return userDtos;

        } catch (Exception e) {
            log.error("Error fetching today's collections: {}", e.getMessage(), e);
            throw new ApplicationException("Error fetching today's collections: " + e.getMessage(), HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get paginated list of retailer details that have collections for today
     * Sorted by distance from logged-in user (nearest first), retailers without coordinates at the end
     * @param pageNumber Page number (0-indexed)
     * @param pageSize Number of items per page
     * @return Page of CollectionRetailerDetailDto objects
     * @throws ApplicationException if processing fails
     */
    public Page<CollectionRetailerDetailDto> getRetailersWithTodayCollections(Boolean isCompleted, int pageNumber, int pageSize) throws ApplicationException {
        log.info("AgentService getRetailersWithTodayCollections started - isCompleted: {}, pageNumber: {}, pageSize: {}",
                isCompleted, pageNumber, pageSize);

        try {
            LocalDate today = LocalDate.now();

            // Get user's coordinates from session
            String userLatStr = (String) httpSession.getAttribute("latitude");
            String userLngStr = (String) httpSession.getAttribute("longitude");
            Double userLat = parseCoordinate(userLatStr);
            Double userLng = parseCoordinate(userLngStr);

            log.info("User coordinates from session - lat: {}, lng: {}", userLat, userLng);

            // Fetch ALL retailers with today's collections filtered by isCompleted
            List<CollectionRetailerDetail> allRetailers =
                collectionRetailerDetailRepository.findAllRetailersWithCollectionsByDateAndCompleted(today, isCompleted);

            log.info("Found {} total retailers with collections for today", allRetailers.size());

            // Fetch all CollectionData for these retailers
            List<Long> retailerIds = allRetailers.stream()
                    .map(CollectionRetailerDetail::getId)
                    .collect(Collectors.toList());

            List<CollectionData> allCollectionData = new ArrayList<>();
            if (!retailerIds.isEmpty()) {
                allCollectionData = collectionDataRepository.findByCollectionRetailerDetailIdInAndCollectionDate(
                        retailerIds, today);
                log.info("Found {} collection data entries for {} retailers", allCollectionData.size(), retailerIds.size());
            }

            // Group CollectionData by retailer ID
            Map<Long, List<CollectionData>> collectionDataMap = allCollectionData.stream()
                    .collect(Collectors.groupingBy(CollectionData::getCollectionRetailerDetailId));

            // Convert to DTOs with distance calculation
            List<CollectionRetailerDetailDto> allDtos = allRetailers.stream()
                    .map(retailer -> {
                        Double distance = calculateDistance(userLat, userLng,
                                parseCoordinate(retailer.getLatitude()),
                                parseCoordinate(retailer.getLongitude()));
                        return convertToDto(retailer,
                                collectionDataMap.getOrDefault(retailer.getId(), new ArrayList<>()),
                                distance);
                    })
                    .collect(Collectors.toList());

            // Sort: retailers with coordinates first (by distance ascending), then those without coordinates
            allDtos.sort((a, b) -> {
                if (a.getDistance() == null && b.getDistance() == null) {
                    return 0; // Both null, maintain original order
                } else if (a.getDistance() == null) {
                    return 1; // a has no distance, move to end
                } else if (b.getDistance() == null) {
                    return -1; // b has no distance, move to end
                } else {
                    return Double.compare(a.getDistance(), b.getDistance()); // Sort by distance ascending
                }
            });

            // Apply manual pagination
            int totalElements = allDtos.size();
            int start = pageNumber * pageSize;
            int end = Math.min(start + pageSize, totalElements);

            List<CollectionRetailerDetailDto> pagedDtos;
            if (start >= totalElements) {
                pagedDtos = new ArrayList<>();
            } else {
                pagedDtos = allDtos.subList(start, end);
            }

            Pageable pageable = PageRequest.of(pageNumber, pageSize);
            Page<CollectionRetailerDetailDto> dtoPage = new PageImpl<>(pagedDtos, pageable, totalElements);

            log.info("AgentService getRetailersWithTodayCollections completed - returning {} DTOs (page {} of {})",
                    dtoPage.getNumberOfElements(), pageNumber, dtoPage.getTotalPages());
            return dtoPage;

        } catch (Exception e) {
            log.error("Error fetching retailers with today's collections: {}", e.getMessage(), e);
            throw new ApplicationException("Error fetching retailers with today's collections: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Parse coordinate string to Double
     */
    private Double parseCoordinate(String coordinate) {
        if (coordinate == null || coordinate.trim().isEmpty()) {
            return null;
        }
        try {
            return Double.parseDouble(coordinate.trim());
        } catch (NumberFormatException e) {
            log.warn("Failed to parse coordinate: {}", coordinate);
            return null;
        }
    }

    /**
     * Calculate distance between two coordinates using Haversine formula
     * @return Distance in kilometers, or null if any coordinate is missing
     */
    private Double calculateDistance(Double lat1, Double lng1, Double lat2, Double lng2) {
        if (lat1 == null || lng1 == null || lat2 == null || lng2 == null) {
            return null;
        }

        final double EARTH_RADIUS_KM = 6371.0;

        double lat1Rad = Math.toRadians(lat1);
        double lat2Rad = Math.toRadians(lat2);
        double deltaLat = Math.toRadians(lat2 - lat1);
        double deltaLng = Math.toRadians(lng2 - lng1);

        double a = Math.sin(deltaLat / 2) * Math.sin(deltaLat / 2) +
                   Math.cos(lat1Rad) * Math.cos(lat2Rad) *
                   Math.sin(deltaLng / 2) * Math.sin(deltaLng / 2);

        double c = 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a));

        double distance = EARTH_RADIUS_KM * c;

        // Round to 2 decimal places
        return Math.round(distance * 100.0) / 100.0;
    }

    /**
     * Convert CollectionRetailerDetail entity to DTO with CollectionData and distance
     */
    private CollectionRetailerDetailDto convertToDto(CollectionRetailerDetail entity,
                                                      List<CollectionData> collectionDataList,
                                                      Double distance) {
        // Convert CollectionData entities to DTOs
        List<CollectionDataDto> collectionDataDtos = collectionDataList.stream()
                .map(this::convertCollectionDataToDto)
                .collect(Collectors.toList());

        // Calculate coordinate confidence in real-time based on current H3 verified zone data
        String coordinateConfidence = "LOW"; // Default value
        try {
            coordinateConfidence = h3Service.calculateConfidence(entity.getH3CellId());
        } catch (Exception e) {
            log.error("H3Service error calculating confidence for retailerId: {}, h3CellId: {}, error: {}",
                    entity.getId(), entity.getH3CellId(), e.getMessage(), e);
            emailService.sendErrorNotification(
                    "ops@example.com",
                    "H3Service Error - calculateConfidence",
                    e,
                    "production-server-1",
                    "Production",
                    "AgentService"
            );
        }

        return CollectionRetailerDetailDto.builder()
                .id(entity.getId())
                .lenderId(entity.getLenderId())
                .borrowerId(entity.getBorrowerId())
                .borrowerOwnBusinessName(entity.getBorrowerOwnBusinessName())
                .borrowerBusinessName(entity.getBorrowerBusinessName())
                .borrowerPhoneNumber(entity.getBorrowerPhoneNumber())
                .borrowerOwnerPhoneNumber(entity.getBorrowerOwnerPhoneNumber())
                .borrowerName(entity.getBorrowerName())
                .lenderName(entity.getLenderName())
                .lenderPhoneNumber(entity.getLenderPhoneNumber())
                .tenor(entity.getTenor())
                .installments(entity.getInstallments())
                .payAfter(entity.getPayAfter())
                .partyCode(entity.getPartyCode())
                .address(entity.getBorrowerBusinessName() + " " + entity.getAddress())
                .totalAmount(entity.getTotalAmount())
                .remarks(entity.getRemarks())
                .longitude(entity.getLongitude())
                .latitude(entity.getLatitude())
                .distance(distance)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .collectionDataList(collectionDataDtos)
                .completed(entity.getCompleted())
                .statusText(StringUtils.hasText(entity.getStatus()) ? entity.getStatus() : "Not Visited Today")
                .coordinateConfidence(coordinateConfidence)
                .build();
    }

    /**
     * Convert CollectionData entity to DTO
     */
    private CollectionDataDto convertCollectionDataToDto(CollectionData entity) {
        // Calculate remaining bill amount: billAmount - receivedAmount
        // If receivedAmount is negative, it gets added (a - (-b) = a + b)
        Double billAmount = entity.getBillAmount();
        Double receivedAmount = entity.getReceivedAmount();
        Double remainingAmount = billAmount;
        if (billAmount != null) {
            remainingAmount = billAmount - (receivedAmount != null ? receivedAmount : 0.0);
        }

        return CollectionDataDto.builder()
                .id(entity.getId())
                .collectionRetailerDetailId(entity.getCollectionRetailerDetailId())
                .lenderId(entity.getLenderId())
                .billNo(entity.getBillNo())
                .billDate(entity.getBillDate())
                .pendingAmount(remainingAmount)
                .billAmount(billAmount)
                .receivedAmount(entity.getReceivedAmount())
                .dueDate(entity.getDueDate())
                .collectionDate(entity.getCollectionDate())
                .remarks(entity.getRemarks())
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    /**
     * Create collection ledger entry
     * @param request Collection ledger request data
     * @param agentId ID of the agent creating the entry
     * @return Created CollectionLedger entity
     * @throws ApplicationException if creation fails
     */
    public CollectionLedger createCollectionLedger(CreateCollectionLedgerRequest request, Long agentId) throws ApplicationException {
        log.info("AgentService createCollectionLedger started - agentId: {}, collectionRetailerDetailId: {}",
                agentId, request.getCollectionRetailerDetailId());

        try {
            // Validate collection retailer detail exists
            Optional<CollectionRetailerDetail> retailerDetailOpt =
                collectionRetailerDetailRepository.findById(request.getCollectionRetailerDetailId());

            if (retailerDetailOpt.isEmpty()) {
                log.error("CollectionRetailerDetail not found with ID: {}", request.getCollectionRetailerDetailId());
                throw new ApplicationException("Collection retailer detail not found", HttpStatus.BAD_REQUEST);
            }

            CollectionRetailerDetail collectionRetailerDetail = retailerDetailOpt.get();

            collectionRetailerDetail.setCompleted(Boolean.TRUE);
            collectionRetailerDetail.setStatus("Collected");
            collectionRetailerDetail = collectionRetailerDetailRepository.save(collectionRetailerDetail);

            // Create collection ledger entry
            CollectionLedger collectionLedger = CollectionLedger.builder()
                    .agentId(agentId)
                    .modeOfPayment(request.getModeOfPayment())
                    .amount(request.getAmount())
                    .referenceNo(request.getReferenceNo())
                    .collectionRetailerDetailId(request.getCollectionRetailerDetailId())
                    .documentUrl(request.getDocumentUrl())
                    .build();

            CollectionLedger savedLedger = collectionLedgerRepository.save(collectionLedger);
            log.info("CollectionLedger created successfully with ID: {}", savedLedger.getId());

            return savedLedger;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating collection ledger: {}", e.getMessage(), e);
            throw new ApplicationException("Error creating collection ledger: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Upload collection ledger document to S3 and update the document URL
     * @param file Document file to upload
     * @param collectionLedgerId ID of the collection ledger
     * @return Updated CollectionLedger entity
     * @throws ApplicationException if upload or update fails
     */
    public CollectionLedger uploadCollectionLedgerDocument(MultipartFile file, Long collectionLedgerId) throws ApplicationException {
        log.info("AgentService uploadCollectionLedgerDocument started - collectionLedgerId: {}, fileName: {}",
                collectionLedgerId, file.getOriginalFilename());

        try {
            // Validate collection ledger exists
            Optional<CollectionLedger> collectionLedgerOpt = collectionLedgerRepository.findById(collectionLedgerId);

            if (collectionLedgerOpt.isEmpty()) {
                log.error("CollectionLedger not found with ID: {}", collectionLedgerId);
                throw new ApplicationException("Collection ledger not found", HttpStatus.BAD_REQUEST);
            }

            // Extract file information
            String originalFilename = file.getOriginalFilename();
            String contentType = file.getContentType();
            byte[] fileContent = file.getBytes();

            // Upload document to S3
            log.info("Uploading document to S3 for collectionLedgerId: {}", collectionLedgerId);
            String s3Path = s3Service.uploadCollectionLedgerDocument(collectionLedgerId, originalFilename, fileContent, contentType);
            log.info("Document uploaded successfully to S3. Path: {}", s3Path);

            // Update collection ledger with document URL
            CollectionLedger collectionLedger = collectionLedgerOpt.get();
            collectionLedger.setDocumentUrl(s3Path);

            CollectionLedger updatedLedger = collectionLedgerRepository.save(collectionLedger);
            log.info("CollectionLedger updated successfully with document URL for ID: {}", collectionLedgerId);

            return updatedLedger;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error uploading collection ledger document: {}", e.getMessage(), e);
            throw new ApplicationException("Error uploading collection ledger document: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get paginated list of collection ledgers with optional filters
     * @param collectionRetailerDetailId Optional filter by collection retailer detail ID
     * @param agentId Optional filter by agent ID
     * @param pageNumber Page number (0-indexed)
     * @param pageSize Number of items per page
     * @return Page of CollectionLedgerDto objects
     * @throws ApplicationException if processing fails
     */
    public Page<CollectionLedgerDto> getCollectionLedgers(Long collectionRetailerDetailId, Long agentId,
                                                           int pageNumber, int pageSize) throws ApplicationException {
        log.info("AgentService getCollectionLedgers started - collectionRetailerDetailId: {}, agentId: {}, pageNumber: {}, pageSize: {}",
                collectionRetailerDetailId, agentId, pageNumber, pageSize);

        try {
            Pageable pageable = PageRequest.of(pageNumber, pageSize);

            // Fetch paginated CollectionLedger entities with filters
            Page<CollectionLedger> ledgerPage = collectionLedgerRepository.findByFilters(
                    collectionRetailerDetailId, agentId, pageable);

            log.info("Found {} collection ledgers (page {} of {}, totalElements: {})",
                    ledgerPage.getNumberOfElements(),
                    ledgerPage.getNumber(),
                    ledgerPage.getTotalPages(),
                    ledgerPage.getTotalElements());

            // Convert entities to DTOs with public document URLs
            Page<CollectionLedgerDto> dtoPage = ledgerPage.map(this::convertCollectionLedgerToDto);

            log.info("AgentService getCollectionLedgers completed - returning {} DTOs",
                    dtoPage.getNumberOfElements());
            return dtoPage;

        } catch (Exception e) {
            log.error("Error fetching collection ledgers: {}", e.getMessage(), e);
            throw new ApplicationException("Error fetching collection ledgers: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Convert CollectionLedger entity to DTO with public document URL
     */
    private CollectionLedgerDto convertCollectionLedgerToDto(CollectionLedger entity) {
        String publicDocumentUrl = null;

        // Get public URL if documentUrl is not empty
        if (!StringUtils.isEmpty(entity.getDocumentUrl())) {
            try {
                publicDocumentUrl = s3Service.getCollectionLedgerDocumentUrl(entity.getDocumentUrl());
                log.debug("Generated public URL for collection ledger ID: {}", entity.getId());
            } catch (Exception e) {
                log.warn("Failed to generate public URL for collection ledger ID: {}, documentUrl: {}. Error: {}",
                        entity.getId(), entity.getDocumentUrl(), e.getMessage());
            }
        }

        return CollectionLedgerDto.builder()
                .id(entity.getId())
                .agentId(entity.getAgentId())
                .modeOfPayment(entity.getModeOfPayment())
                .amount(entity.getAmount())
                .referenceNo(entity.getReferenceNo())
                .collectionRetailerDetailId(entity.getCollectionRetailerDetailId())
                .documentUrl(entity.getDocumentUrl())
                .publicDocumentUrl(publicDocumentUrl)
                .createdAt(entity.getCreatedAt())
                .updatedAt(entity.getUpdatedAt())
                .build();
    }

    /**
     * Create agent check-in entry
     * @param request Agent check-in request data
     * @param agentId ID of the agent checking in
     * @return Created AgentCheckin entity
     * @throws ApplicationException if creation fails
     */
    public AgentCheckin createAgentCheckin(AgentCheckinRequest request, Long agentId) throws ApplicationException {
        log.info("AgentService createAgentCheckin started - agentId: {}, collectionRetailerDetailId: {}",
                agentId, request.getCollectionRetailerDetailId());

        try {
            // Validate collection retailer detail exists
            Optional<CollectionRetailerDetail> retailerDetailOpt =
                collectionRetailerDetailRepository.findById(request.getCollectionRetailerDetailId());

            if (retailerDetailOpt.isEmpty()) {
                log.error("CollectionRetailerDetail not found with ID: {}", request.getCollectionRetailerDetailId());
                throw new ApplicationException("Collection retailer detail not found", HttpStatus.BAD_REQUEST);
            }

            CollectionRetailerDetail retailerDetail = retailerDetailOpt.get();

            retailerDetail.setStatus("Visited - Not Collected");
            retailerDetail = collectionRetailerDetailRepository.save(retailerDetail);

            String systemRemarks;

            // Check if retailer's latitude and longitude are empty
            boolean retailerLocationEmpty = !StringUtils.hasText(retailerDetail.getLatitude())
                    || !StringUtils.hasText(retailerDetail.getLongitude());

            if (retailerLocationEmpty) {
                // Update retailer location with agent's current location
                retailerDetail.setLatitude(request.getLatitude());
                retailerDetail.setLongitude(request.getLongitude());
                collectionRetailerDetailRepository.save(retailerDetail);

                systemRemarks = "Retail location is set with current location";
                log.info("Updated CollectionRetailerDetail ID: {} with lat: {}, lng: {}",
                        retailerDetail.getId(), request.getLatitude(), request.getLongitude());
            } else {
                // Calculate distance between agent checkin and retailer location
                Double checkinLat = parseCoordinate(request.getLatitude());
                Double checkinLng = parseCoordinate(request.getLongitude());
                Double retailerLat = parseCoordinate(retailerDetail.getLatitude());
                Double retailerLng = parseCoordinate(retailerDetail.getLongitude());

                Double distance = calculateDistance(checkinLat, checkinLng, retailerLat, retailerLng);

                if (distance != null) {
                    systemRemarks = "checkin location is " + distance + " kms away from retail location";
                    log.info("Distance calculated for checkin: {} kms from retailer ID: {}",
                            distance, retailerDetail.getId());
                } else {
                    systemRemarks = "Unable to calculate distance - invalid coordinates";
                    log.warn("Unable to calculate distance for checkin - invalid coordinates");
                }
            }

            // Update retailer location with agent's current location
            retailerDetail.setLatitude(request.getLatitude());
            retailerDetail.setLongitude(request.getLongitude());
            collectionRetailerDetailRepository.save(retailerDetail);

            // Create agent check-in entry with system remarks
            AgentCheckin agentCheckin = AgentCheckin.builder()
                    .agentId(agentId)
                    .collectionRetailerDetailId(request.getCollectionRetailerDetailId())
                    .latitude(request.getLatitude())
                    .longitude(request.getLongitude())
                    .systemRemarks(systemRemarks)
                    .build();

            AgentCheckin savedCheckin = agentCheckinRepository.save(agentCheckin);
            log.info("AgentCheckin created successfully with ID: {}, systemRemarks: {}",
                    savedCheckin.getId(), systemRemarks);

            // Update H3 indexing for the retailer (isVerified = true since agent physically checked in)
            try {
                h3Service.updateRetailerH3Index(request.getCollectionRetailerDetailId(),
                        request.getLatitude(), request.getLongitude(), true);
            } catch (Exception e) {
                log.error("H3Service error updating H3 index for retailerId: {}, lat: {}, lng: {}, error: {}",
                        request.getCollectionRetailerDetailId(), request.getLatitude(), request.getLongitude(), e.getMessage(), e);
                emailService.sendErrorNotification(
                        "ops@example.com",
                        "H3Service Error - updateRetailerH3Index (AgentCheckin)",
                        e,
                        "production-server-1",
                        "Production",
                        "AgentService"
                );
            }

            return savedCheckin;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating agent check-in: {}", e.getMessage(), e);
            throw new ApplicationException("Error creating agent check-in: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Create agent remarks entry
     * @param request Agent remarks request data
     * @param agentId ID of the agent creating the remarks
     * @return Created AgentRemarksDto
     * @throws ApplicationException if creation fails
     */
    public AgentRemarksDto createAgentRemarks(CreateAgentRemarksRequest request, Long agentId) throws ApplicationException {
        log.info("AgentService createAgentRemarks started - agentId: {}, collectionRetailerDetailId: {}",
                agentId, request.getCollectionRetailerDetailId());

        try {
            // Validate collection retailer detail exists
            Optional<CollectionRetailerDetail> retailerDetailOpt =
                collectionRetailerDetailRepository.findById(request.getCollectionRetailerDetailId());

            if (retailerDetailOpt.isEmpty()) {
                log.error("CollectionRetailerDetail not found with ID: {}", request.getCollectionRetailerDetailId());
                throw new ApplicationException("Collection retailer detail not found", HttpStatus.BAD_REQUEST);
            }

            CollectionRetailerDetail collectionRetailerDetail = retailerDetailOpt.get();

            collectionRetailerDetail.setCompleted(Boolean.TRUE);
            collectionRetailerDetail.setStatus("Remarks Added");
            collectionRetailerDetail = collectionRetailerDetailRepository.save(collectionRetailerDetail);

            // Get latitude and longitude from session
            String latitude = (String) httpSession.getAttribute("latitude");
            String longitude = (String) httpSession.getAttribute("longitude");

            // Create agent remarks entry
            AgentRemarks agentRemarks = AgentRemarks.builder()
                    .agentId(agentId)
                    .remarks(request.getRemarks())
                    .collectionRetailerDetailId(request.getCollectionRetailerDetailId())
                    .latitude(latitude)
                    .longitude(longitude)
                    .build();

            AgentRemarks savedRemarks = agentRemarksRepository.save(agentRemarks);
            log.info("AgentRemarks created successfully with ID: {}", savedRemarks.getId());

            return convertAgentRemarksToDto(savedRemarks);

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error creating agent remarks: {}", e.getMessage(), e);
            throw new ApplicationException("Error creating agent remarks: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Get paginated list of agent remarks for a collection retailer detail
     * @param collectionRetailerDetailId The collection retailer detail ID
     * @param pageNumber Page number (0-indexed)
     * @param pageSize Number of items per page
     * @return Page of AgentRemarksDto objects ordered by createdAt descending
     * @throws ApplicationException if processing fails
     */
    public Page<AgentRemarksDto> getAgentRemarksByRetailerId(Long collectionRetailerDetailId, int pageNumber, int pageSize) throws ApplicationException {
        log.info("AgentService getAgentRemarksByRetailerId started - collectionRetailerDetailId: {}, pageNumber: {}, pageSize: {}",
                collectionRetailerDetailId, pageNumber, pageSize);

        try {
            // Validate collection retailer detail exists
            Optional<CollectionRetailerDetail> retailerDetailOpt =
                collectionRetailerDetailRepository.findById(collectionRetailerDetailId);

            if (retailerDetailOpt.isEmpty()) {
                log.error("CollectionRetailerDetail not found with ID: {}", collectionRetailerDetailId);
                throw new ApplicationException("Collection retailer detail not found", HttpStatus.BAD_REQUEST);
            }

            Pageable pageable = PageRequest.of(pageNumber, pageSize);

            // Fetch paginated remarks ordered by createdAt descending
            Page<AgentRemarks> remarksPage = agentRemarksRepository
                    .findByCollectionRetailerDetailIdOrderByCreatedAtDesc(collectionRetailerDetailId, pageable);

            log.info("Found {} remarks for collectionRetailerDetailId: {} (page {} of {}, totalElements: {})",
                    remarksPage.getNumberOfElements(), collectionRetailerDetailId,
                    remarksPage.getNumber(), remarksPage.getTotalPages(), remarksPage.getTotalElements());

            // Convert to DTOs
            Page<AgentRemarksDto> dtoPage = remarksPage.map(this::convertAgentRemarksToDto);

            log.info("AgentService getAgentRemarksByRetailerId completed - returning {} DTOs", dtoPage.getNumberOfElements());
            return dtoPage;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error fetching agent remarks: {}", e.getMessage(), e);
            throw new ApplicationException("Error fetching agent remarks: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Convert AgentRemarks entity to DTO
     */
    private AgentRemarksDto convertAgentRemarksToDto(AgentRemarks entity) {
        return AgentRemarksDto.builder()
                .id(entity.getId())
                .agentId(entity.getAgentId())
                .remarks(entity.getRemarks())
                .collectionRetailerDetailId(entity.getCollectionRetailerDetailId())
                .latitude(entity.getLatitude())
                .longitude(entity.getLongitude())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    /**
     * Get paginated list of agent checkins for the logged-in agent
     * @param agentId The agent ID (from logged-in user token)
     * @param pageNumber Page number (0-indexed)
     * @param pageSize Number of items per page
     * @return Page of AgentCheckinDto objects ordered by createdAt descending
     * @throws ApplicationException if processing fails
     */
    public Page<AgentCheckinDto> getAgentCheckins(Long agentId, Long collectionRetailerDetailId, int pageNumber, int pageSize) throws ApplicationException {
        log.info("AgentService getAgentCheckins started - agentId: {}, collectionRetailerDetailId: {}, pageNumber: {}, pageSize: {}",
                agentId, collectionRetailerDetailId, pageNumber, pageSize);

        try {
            Pageable pageable = PageRequest.of(pageNumber, pageSize);

            // Fetch paginated checkins ordered by createdAt descending
            Page<AgentCheckin> checkinPage;
            if (collectionRetailerDetailId != null) {
                checkinPage = agentCheckinRepository
                        .findByAgentIdAndCollectionRetailerDetailIdOrderByCreatedAtDesc(agentId, collectionRetailerDetailId, pageable);
            } else {
                checkinPage = agentCheckinRepository
                        .findByAgentIdOrderByCreatedAtDesc(agentId, pageable);
            }

            log.info("Found {} checkins for agentId: {} (page {} of {}, totalElements: {})",
                    checkinPage.getNumberOfElements(), agentId,
                    checkinPage.getNumber(), checkinPage.getTotalPages(), checkinPage.getTotalElements());

            // Convert to DTOs
            Page<AgentCheckinDto> dtoPage = checkinPage.map(this::convertAgentCheckinToDto);

            log.info("AgentService getAgentCheckins completed - returning {} DTOs", dtoPage.getNumberOfElements());
            return dtoPage;

        } catch (Exception e) {
            log.error("Error fetching agent checkins: {}", e.getMessage(), e);
            throw new ApplicationException("Error fetching agent checkins: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Convert AgentCheckin entity to DTO
     */
    private AgentCheckinDto convertAgentCheckinToDto(AgentCheckin entity) {
        return AgentCheckinDto.builder()
                .id(entity.getId())
                .agentId(entity.getAgentId())
                .collectionRetailerDetailId(entity.getCollectionRetailerDetailId())
                .latitude(entity.getLatitude())
                .longitude(entity.getLongitude())
                .systemRemarks(entity.getSystemRemarks())
                .createdAt(entity.getCreatedAt())
                .build();
    }

    /**
     * Update borrower owner phone number for a collection retailer detail
     * @param collectionRetailerDetailId The collection retailer detail ID
     * @param borrowerOwnerPhoneNumber The new phone number to set
     * @return true if update was successful
     * @throws ApplicationException if update fails
     */
    public Boolean updateBorrowerOwnerPhoneNumber(Long collectionRetailerDetailId, String borrowerOwnerPhoneNumber) throws ApplicationException {
        log.info("AgentService updateBorrowerOwnerPhoneNumber started - collectionRetailerDetailId: {}, borrowerOwnerPhoneNumber: {}",
                collectionRetailerDetailId, borrowerOwnerPhoneNumber);

        try {
            Optional<CollectionRetailerDetail> retailerDetailOpt =
                collectionRetailerDetailRepository.findById(collectionRetailerDetailId);

            if (retailerDetailOpt.isEmpty()) {
                log.error("CollectionRetailerDetail not found with ID: {}", collectionRetailerDetailId);
                throw new ApplicationException("Collection retailer detail not found", HttpStatus.BAD_REQUEST);
            }

            CollectionRetailerDetail retailerDetail = retailerDetailOpt.get();
            retailerDetail.setBorrowerOwnerPhoneNumber(borrowerOwnerPhoneNumber);
            collectionRetailerDetailRepository.save(retailerDetail);

            log.info("Successfully updated borrowerOwnerPhoneNumber for collectionRetailerDetailId: {}", collectionRetailerDetailId);
            return true;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating borrower owner phone number: {}", e.getMessage(), e);
            throw new ApplicationException("Error updating borrower owner phone number: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }

    /**
     * Update collection retailer detail with latitude, longitude, and address
     * Only updates fields that are not null in the request
     * @param request The update request containing collectionRetailerDetailId and optional fields
     * @return true if update was successful
     * @throws ApplicationException if update fails
     */
    public Boolean updateRetailerDetail(UpdateRetailerDetailRequest request) throws ApplicationException {
        log.info("AgentService updateRetailerDetail started - collectionRetailerDetailId: {}",
                request.getCollectionRetailerDetailId());

        try {
            Optional<CollectionRetailerDetail> retailerDetailOpt =
                collectionRetailerDetailRepository.findById(request.getCollectionRetailerDetailId());

            if (retailerDetailOpt.isEmpty()) {
                log.error("CollectionRetailerDetail not found with ID: {}", request.getCollectionRetailerDetailId());
                throw new ApplicationException("Collection retailer detail not found", HttpStatus.BAD_REQUEST);
            }

            CollectionRetailerDetail retailerDetail = retailerDetailOpt.get();

            // Update latitude if not null
            if (request.getLatitude() != null) {
                retailerDetail.setLatitude(request.getLatitude());
                log.info("Updating latitude to: {}", request.getLatitude());
            }

            // Update longitude if not null
            if (request.getLongitude() != null) {
                retailerDetail.setLongitude(request.getLongitude());
                log.info("Updating longitude to: {}", request.getLongitude());
            }

            // Update address if not null
            if (request.getAddress() != null) {
                retailerDetail.setAddress(request.getAddress());
                log.info("Updating address to: {}", request.getAddress());
            }

            collectionRetailerDetailRepository.save(retailerDetail);

            // Update H3 indexing if coordinates were updated (isVerified = true since manually set)
            if (request.getLatitude() != null || request.getLongitude() != null) {
                String lat = request.getLatitude() != null ? request.getLatitude() : retailerDetail.getLatitude();
                String lng = request.getLongitude() != null ? request.getLongitude() : retailerDetail.getLongitude();
                try {
                    h3Service.updateRetailerH3Index(request.getCollectionRetailerDetailId(), lat, lng, true);
                } catch (Exception e) {
                    log.error("H3Service error updating H3 index for retailerId: {}, lat: {}, lng: {}, error: {}",
                            request.getCollectionRetailerDetailId(), lat, lng, e.getMessage(), e);
                    emailService.sendErrorNotification(
                            "ops@example.com",
                            "H3Service Error - updateRetailerH3Index (updateRetailerDetail)",
                            e,
                            "production-server-1",
                            "Production",
                            "AgentService"
                    );
                }
            }

            log.info("Successfully updated CollectionRetailerDetail with ID: {}", request.getCollectionRetailerDetailId());
            return true;

        } catch (ApplicationException e) {
            throw e;
        } catch (Exception e) {
            log.error("Error updating retailer detail: {}", e.getMessage(), e);
            throw new ApplicationException("Error updating retailer detail: " + e.getMessage(),
                    HttpStatus.INTERNAL_SERVER_ERROR);
        }
    }
}