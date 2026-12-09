package com.tapup.user_bff.service;

import com.tapup.user_bff.dto.program.PartnerProgramMasterDto;
import com.tapup.user_bff.model.program.PartnerProgramMaster;
import com.tapup.user_bff.repository.PartnerProgramMasterRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class PartnerProgramMasterService {

    private final PartnerProgramMasterRepository partnerProgramMasterRepository;

    @Autowired
    public PartnerProgramMasterService(PartnerProgramMasterRepository partnerProgramMasterRepository) {
        this.partnerProgramMasterRepository = partnerProgramMasterRepository;
    }

    /**
     * Create or update partner program master
     * @param partnerProgramMasterDto the DTO containing program data
     * @return the saved/updated program
     */
    public PartnerProgramMaster createOrUpdatePartnerProgramMaster(PartnerProgramMasterDto partnerProgramMasterDto) {
        log.info("Creating or updating partner program master: {}", partnerProgramMasterDto.getProgramType());
        
        PartnerProgramMaster partnerProgramMaster;
        
        if (partnerProgramMasterDto.getId() != null) {
            // Update existing program
            Optional<PartnerProgramMaster> existingProgram = partnerProgramMasterRepository.findById(partnerProgramMasterDto.getId());
            if (existingProgram.isPresent()) {
                partnerProgramMaster = existingProgram.get();
                log.info("Updating existing program with ID: {}", partnerProgramMasterDto.getId());
            } else {
                log.warn("Program with ID {} not found, creating new program", partnerProgramMasterDto.getId());
                partnerProgramMaster = new PartnerProgramMaster();
            }
        } else {
            // Create new program
            partnerProgramMaster = new PartnerProgramMaster();
            log.info("Creating new program");
        }
        
        // Update fields
        partnerProgramMaster.setProgramType(partnerProgramMasterDto.getProgramType().name());
        partnerProgramMaster.setPartnerType(partnerProgramMasterDto.getPartnerType());
        partnerProgramMaster.setMinPercentage(partnerProgramMasterDto.getMinPercentage());
        partnerProgramMaster.setMaxPercentage(partnerProgramMasterDto.getMaxPercentage());
        partnerProgramMaster.setMaxRewardInRupees(partnerProgramMasterDto.getMaxRewardInRupees());
        partnerProgramMaster.setStartDate(partnerProgramMasterDto.getStartDate());
        partnerProgramMaster.setEndDate(partnerProgramMasterDto.getEndDate());
        partnerProgramMaster.setIsActive(partnerProgramMasterDto.getIsActive());
        
        // Save the entity
        PartnerProgramMaster savedProgram = partnerProgramMasterRepository.save(partnerProgramMaster);
        log.info("Successfully saved/updated program with ID: {}", savedProgram.getId());
        
        return savedProgram;
    }

    /**
     * Find active partner program by program type
     * @param programType the program type to search for
     * @return Optional containing the active program if found
     */
    public List<PartnerProgramMaster> findActiveProgramByType(String programType) {
        log.info("Finding active program by type: {}", programType);
        List<PartnerProgramMaster> program = partnerProgramMasterRepository
                .findByProgramTypeAndIsActive(programType);
        
        if (!CollectionUtils.isEmpty(program)) {
            log.info("Found active program count: {} for type: {}", program.size(), programType);
        } else {
            log.info("No active program found for type: {}", programType);
        }
        
        return program;
    }

    /**
     * Find active partner program by program type and partner type
     * @param programType the program type to search for
     * @param partnerType the partner type to search for
     * @return Optional containing the active program if found
     */
    public Optional<PartnerProgramMaster> findActiveProgramByTypeAndPartner(String programType, String partnerType) {
        log.info("Finding active program by type: {} and partner: {}", programType, partnerType);
        Optional<PartnerProgramMaster> program = partnerProgramMasterRepository
                .findByProgramTypeAndPartnerTypeAndIsActive(programType, partnerType);
        
        if (program.isPresent()) {
            log.info("Found active program: {} for type: {} and partner: {}", 
                    program.get().getProgramType(), programType, partnerType);
        } else {
            log.info("No active program found for type: {} and partner: {}", programType, partnerType);
        }
        
        return program;
    }

    /**
     * Save partner program master
     * @param partnerProgramMaster the program to save
     * @return the saved program
     */
    public PartnerProgramMaster savePartnerProgramMaster(PartnerProgramMaster partnerProgramMaster) {
        log.info("Saving partner program master: {}", partnerProgramMaster.getProgramType());
        return partnerProgramMasterRepository.save(partnerProgramMaster);
    }

    /**
     * Find partner program master by ID
     * @param id the program ID
     * @return Optional containing the program if found
     */
    public Optional<PartnerProgramMaster> findById(Long id) {
        log.info("Finding partner program master by ID: {}", id);
        return partnerProgramMasterRepository.findById(id);
    }

    /**
     * Get paginated list of partner program masters
     * @param pageable pagination and sorting parameters
     * @return Page containing partner program masters
     */
    public Page<PartnerProgramMaster> getPartnerProgramMasters(Pageable pageable) {
        log.info("Getting partner program masters with pagination: {}", pageable);
        return partnerProgramMasterRepository.findAll(pageable);
    }
} 