package com.tapup.user_bff.service;

import com.tapup.user_bff.model.LoansStages;
import com.tapup.user_bff.repository.LoansStagesRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;

@Slf4j
@Service
public class LoansStagesService {

    private final LoansStagesRepository loansStagesRepository;

    @Autowired
    public LoansStagesService(LoansStagesRepository loansStagesRepository) {
        this.loansStagesRepository = loansStagesRepository;
    }


    public void createLoanStage(Long loanId, String status) {
        LoansStages loansStages = LoansStages.builder()
                .loanId(loanId)
                .stage(status)
                .build();
        loansStagesRepository.save(loansStages);
    }

}
