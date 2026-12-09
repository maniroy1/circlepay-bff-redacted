package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.program.PartnerProgramMaster;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface PartnerProgramMasterRepository extends PagingAndSortingRepository<PartnerProgramMaster, Long>, CrudRepository<PartnerProgramMaster, Long> {

    @Query("SELECT ppm FROM PartnerProgramMaster ppm WHERE ppm.programType = :programType AND ppm.isActive = true")
    List<PartnerProgramMaster> findByProgramTypeAndIsActive(@Param("programType") String programType);

    @Query("SELECT ppm FROM PartnerProgramMaster ppm WHERE ppm.programType = :programType AND ppm.partnerType = :partnerType AND ppm.isActive = true")
    Optional<PartnerProgramMaster> findByProgramTypeAndPartnerTypeAndIsActive(@Param("programType") String programType, @Param("partnerType") String partnerType);
} 