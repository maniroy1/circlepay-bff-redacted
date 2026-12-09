package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.User;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.Date;
import java.util.List;
import java.util.Optional;
import java.util.Set;

@Repository
public interface UserRepository extends PagingAndSortingRepository<User, Long>, CrudRepository<User, Long> {

    User findByUserNameAndIsActiveTrue(String userName);

    Optional<User> findByPhoneNumberAndIsActiveTrue(String phoneNumber);

    Optional<User> findByEmail(String email);

    Optional<User> findByEmailAndIsActiveTrue(String email);

    boolean existsByEmail(String email);

    boolean existsByUserName(String userName);

    //Page<User> findByStatus(String status, Pageable pageable);

    List<User> findByIdIn(Set<Long> ids);

    List<User> findByOwnerId(Long ownerId);

    List<User> findByIsOwnerTrue();


}
