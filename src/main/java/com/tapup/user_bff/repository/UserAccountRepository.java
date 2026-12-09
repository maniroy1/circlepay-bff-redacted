package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserAccount;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.Optional;

@Repository
public interface UserAccountRepository extends PagingAndSortingRepository<UserAccount, Long>, CrudRepository<UserAccount, Long> {

    Optional<UserAccount> findByUserName(String userName);
}
