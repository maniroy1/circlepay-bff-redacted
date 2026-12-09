package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.UserQrMapping;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserQrMappingRepository extends PagingAndSortingRepository<UserQrMapping, Long>, CrudRepository<UserQrMapping, Long> {

    Optional<UserQrMapping> findByReference(String reference);
}
