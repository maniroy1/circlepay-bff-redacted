package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.OtpAction;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

@Repository
public interface OtpActionRepository extends PagingAndSortingRepository<OtpAction, Long>, CrudRepository<OtpAction, Long> {

}
