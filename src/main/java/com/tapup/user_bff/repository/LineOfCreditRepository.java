package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.LineOfCredit;
import com.tapup.user_bff.model.User;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.CrudRepository;
import org.springframework.data.repository.PagingAndSortingRepository;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface LineOfCreditRepository extends PagingAndSortingRepository<LineOfCredit, Long>, CrudRepository<LineOfCredit, Long> {

    List<LineOfCredit> findByEmail(String email);



    @Query("SELECT loc FROM LineOfCredit loc WHERE loc.borrowerId = :borrowerId ORDER BY loc.createdAt DESC limit 1")
    Optional<LineOfCredit> findTopByBorrowerIdOrderByCreatedAtDesc(Long borrowerId);


}


