package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.model.SocietyFlats;
import com.tapup.user_bff.model.UserQrMapping;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaSpecificationExecutor;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.time.LocalDate;
import java.util.List;
import java.util.Optional;

@Repository
public interface SocietyFlatsRepository extends PagingAndSortingRepository<SocietyFlats, Long>, CrudRepository<SocietyFlats, Long> , JpaSpecificationExecutor<SocietyFlats> {

    List<SocietyFlats> findBySocietyId(Long societyId);
    List<SocietyFlats> findByAdminId(Long adminId);


    @Query("from SocietyFlats sf where sf.adminId = :adminId")
    public Page<SocietyFlats> findByAdminId(@Param("adminId") Long adminId, Pageable pageable);

    @Query("SELECT DISTINCT sf.block FROM SocietyFlats sf WHERE sf.adminId = :adminId")
    List<String> findDistinctBlocksByAdminId(Long adminId);

}
