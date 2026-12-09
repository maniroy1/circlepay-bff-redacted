package com.tapup.user_bff.controller;

import com.tapup.user_bff.dto.program.PartnerProgramMasterDto;
import com.tapup.user_bff.dto.program.PartnerProgramMasterListResponse;
import com.tapup.user_bff.model.program.PartnerProgramMaster;
import com.tapup.user_bff.service.PartnerProgramMasterService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.List;
import java.util.stream.Collectors;

@Slf4j
@RestController
@RequestMapping("/api/v1/partner-programs")
public class PartnerProgramMasterController {

    private final PartnerProgramMasterService partnerProgramMasterService;

    @Autowired
    public PartnerProgramMasterController(PartnerProgramMasterService partnerProgramMasterService) {
        this.partnerProgramMasterService = partnerProgramMasterService;
    }

    /**
     * Create or update partner program master
     * @param partnerProgramMasterDto the DTO containing program data
     * @return ResponseEntity with the saved/updated program
     */
    @PostMapping
    public ResponseEntity<PartnerProgramMasterDto> createOrUpdatePartnerProgramMaster(
            @RequestBody PartnerProgramMasterDto partnerProgramMasterDto) {
        log.info("Received request to create/update partner program: {}", partnerProgramMasterDto.getProgramType());
        
        try {
            PartnerProgramMaster savedProgram = partnerProgramMasterService.createOrUpdatePartnerProgramMaster(partnerProgramMasterDto);
            
            // Convert entity to DTO for response
            PartnerProgramMasterDto responseDto = convertToDto(savedProgram);
            
            log.info("Successfully created/updated partner program with ID: {}", savedProgram.getId());
            return ResponseEntity.ok(responseDto);
            
        } catch (Exception e) {
            log.error("Error creating/updating partner program: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get list of partner program masters with pagination
     * @param page page number (default: 0)
     * @param size page size (default: 20)
     * @param sortBy sort field (default: "id")
     * @param sortDir sort direction (default: "desc")
     * @return ResponseEntity with paginated list of programs
     */
    @GetMapping
    public ResponseEntity<PartnerProgramMasterListResponse> getPartnerProgramMasters(
            @RequestParam(defaultValue = "0") int page,
            @RequestParam(defaultValue = "20") int size,
            @RequestParam(defaultValue = "id") String sortBy,
            @RequestParam(defaultValue = "desc") String sortDir) {
        
        log.info("Received request to get partner programs - page: {}, size: {}, sortBy: {}, sortDir: {}", 
                page, size, sortBy, sortDir);
        
        try {
            // Create pageable object
            Sort sort = Sort.by(Sort.Direction.fromString(sortDir), sortBy);
            Pageable pageable = PageRequest.of(page, size, sort);
            
            // Get paginated data from repository
            Page<PartnerProgramMaster> programPage = partnerProgramMasterService.getPartnerProgramMasters(pageable);
            
            // Convert to DTOs
            List<PartnerProgramMasterDto> programDtos = programPage.getContent().stream()
                    .map(this::convertToDto)
                    .collect(Collectors.toList());
            
            // Build response
            PartnerProgramMasterListResponse response = PartnerProgramMasterListResponse.builder()
                    .programs(programDtos)
                    .totalCount((int) programPage.getTotalElements())
                    .pageNumber(page)
                    .pageSize(size)
                    .hasNext(programPage.hasNext())
                    .hasPrevious(programPage.hasPrevious())
                    .build();
            
            log.info("Successfully retrieved {} partner programs", programDtos.size());
            return ResponseEntity.ok(response);
            
        } catch (Exception e) {
            log.error("Error retrieving partner programs: {}", e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Get partner program master by ID
     * @param id the program ID
     * @return ResponseEntity with the program if found
     */
    @GetMapping("/{id}")
    public ResponseEntity<PartnerProgramMasterDto> getPartnerProgramMasterById(@PathVariable Long id) {
        log.info("Received request to get partner program by ID: {}", id);
        
        try {
            var programOptional = partnerProgramMasterService.findById(id);
            
            if (programOptional.isPresent()) {
                PartnerProgramMasterDto responseDto = convertToDto(programOptional.get());
                log.info("Successfully retrieved partner program with ID: {}", id);
                return ResponseEntity.ok(responseDto);
            } else {
                log.info("Partner program with ID {} not found", id);
                return ResponseEntity.notFound().build();
            }
            
        } catch (Exception e) {
            log.error("Error retrieving partner program by ID {}: {}", id, e.getMessage(), e);
            return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).build();
        }
    }

    /**
     * Convert entity to DTO
     * @param partnerProgramMaster the entity to convert
     * @return the converted DTO
     */
    private PartnerProgramMasterDto convertToDto(PartnerProgramMaster partnerProgramMaster) {
        return PartnerProgramMasterDto.builder()
                .id(partnerProgramMaster.getId())
                .programType(com.tapup.user_bff.app_enum.ProgramType.valueOf(partnerProgramMaster.getProgramType()))
                .partnerType(partnerProgramMaster.getPartnerType())
                .minPercentage(partnerProgramMaster.getMinPercentage())
                .maxPercentage(partnerProgramMaster.getMaxPercentage())
                .maxRewardInRupees(partnerProgramMaster.getMaxRewardInRupees())
                .startDate(partnerProgramMaster.getStartDate())
                .endDate(partnerProgramMaster.getEndDate())
                .isActive(partnerProgramMaster.getIsActive())
                .build();
    }
} 