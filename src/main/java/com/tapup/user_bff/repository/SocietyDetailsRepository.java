package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.SocietyDetails;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface SocietyDetailsRepository extends PagingAndSortingRepository<SocietyDetails, Long>, CrudRepository<SocietyDetails, Long> {
    Optional<SocietyDetails> findByAdminId(Long adminId);
}
