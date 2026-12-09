package com.tapup.user_bff.service;

import com.tapup.user_bff.app_enum.LineOfCreditStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.model.LineOfCredit;
import com.tapup.user_bff.model.mongo.PlanDetails;
import com.tapup.user_bff.model.mongo.SubscriptionDetails;
import com.tapup.user_bff.repository.LineOfCreditRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;

import java.math.BigDecimal;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Optional;

@Slf4j
@Service
public class LineOfCreditService {

    private LineOfCreditRepository lineOfCreditRepository;

    @Autowired
    public LineOfCreditService(LineOfCreditRepository lineOfCreditRepository) {
        this.lineOfCreditRepository = lineOfCreditRepository;
    }

    public LineOfCredit createLineOfCredit(Long lenderId, Long borrowerId, String email) throws ParseException {

        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
        Date date = parser.parse("2054-01-01 09:00:00");

        LineOfCredit lineOfCredit = LineOfCredit.builder()
                .creditLimit(BigDecimal.ZERO)
                .lenderId(lenderId)
                .borrowerId(borrowerId)
                .expirationDate(date)
                .status(LineOfCreditStatus.APPLIED.name())
                .email(email)
                .build();

        return lineOfCreditRepository.save(lineOfCredit);
    }

    public LineOfCredit saveLineOfCredit(LineOfCredit lineOfCredit) {
        return lineOfCreditRepository.save(lineOfCredit);
    }

//    public String getSubRefByEmail(String email) {
//        List<LineOfCredit> lineOfCredits = lineOfCreditRepository.findByEmail(email);
//        if(CollectionUtils.isEmpty(lineOfCredits))
//            return "";
//        else
//            return lineOfCredits.get(lineOfCredits.size() - 1).getSubRefId().toString();
//    }

    public String cancelSubscription(String email) {
        List<LineOfCredit> lineOfCredits = lineOfCreditRepository.findByEmail(email);
        if(CollectionUtils.isEmpty(lineOfCredits))
            return "done";
        else {
            for(LineOfCredit loc : lineOfCredits) {
                loc.setEmail("");
                lineOfCreditRepository.save(loc);
            }
            return "done";
        }
    }

    public Optional<LineOfCredit> getLatestLineOfCreditByBorrower(Long borrowerId) {
        return lineOfCreditRepository.findTopByBorrowerIdOrderByCreatedAtDesc(borrowerId);
    }

}
