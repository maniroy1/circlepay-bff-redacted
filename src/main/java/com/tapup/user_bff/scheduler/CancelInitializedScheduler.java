package com.tapup.user_bff.scheduler;

import com.fasterxml.jackson.core.type.TypeReference;
import com.tapup.user_bff.app_enum.LoanStatus;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CancelSubscriptionRequest;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CancelSubscriptionResponse;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.repository.LineOfCreditRepository;
import com.tapup.user_bff.repository.LoansRepository;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.CollectionUtils;

import java.util.UUID;

@Component
@Slf4j
@ConditionalOnProperty(name = "scheduler.cancel-initialized.enabled", havingValue = "true", matchIfMissing = false)
public class CancelInitializedScheduler {

    private LoansRepository loansRepository;
    private LineOfCreditRepository lineOfCreditRepository;
    private final HttpService httpService;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;

    @Value("${cashfree.cancelsubscription.new.url}")
    private String cancelSubscriptionUrl;


    @Autowired
    public CancelInitializedScheduler(LoansRepository loansRepository,
                                      LineOfCreditRepository lineOfCreditRepository,
                                      HttpService httpService) {
        this.loansRepository = loansRepository;
        this.lineOfCreditRepository = lineOfCreditRepository;
        this.httpService = httpService;
    }

    @Scheduled(cron = "0 0/10 20-22 * * *", zone = "Asia/Kolkata")
    public void execute() throws InterruptedException, ApplicationException {

        log.info("Cancel initialized subscription starts...");

        int pageNumber = 0;
        int pageSize = 50;
        int counter = 0;

        Pageable nextDatePageable = PageRequest.of(0, 1);
        Sort sort = Sort.by(Sort.Order.desc("createdAt"));
        Pageable pageable = PageRequest.of(pageNumber, pageSize, sort);

        Page<Loans> loans = loansRepository.findByStatus(LoanStatus.INITIALIZED.name(), pageable);

        log.info("Initialized loans size : {} ", loans.getContent().size());

        while (!CollectionUtils.isEmpty(loans.getContent())) {

            for(Loans loan : loans.getContent()) {
                counter++;
                try {
                    if(StringUtils.isNotEmpty(loan.getPartner().name()) && loan.getPartner().name().equals(PartnerEnum.CASHFREE.name()) )
                        cancelSubscription(loan.getSubscriptionId());
                } catch (ApplicationException e) {
                    log.error("Cancelling initialized subscription error : ", e);
                }
            }

            if(counter >= 50 && counter < 100) {

                log.info("Sleep for 2 minutes... ");
                Thread.sleep(120000L);

                pageNumber++;
                pageable = PageRequest.of(pageNumber, pageSize, sort);

                loans = loansRepository.findByStatus(LoanStatus.INITIALIZED.name(), pageable);
            } else
                loans = Page.empty();
        }
        log.info("Cancel initialized subscription end...");
    }


    public void cancelSubscription(String subscriptionId) throws ApplicationException {
        //log.info("subscription id {} ", subscriptionId);

        String url = "";
        url = cancelSubscriptionUrl.replace("{subscription_id}", subscriptionId);

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type", "application/json");
        builder.add("x-api-version", "2023-08-01");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        CancelSubscriptionRequest request = CancelSubscriptionRequest.builder()
                .subscriptionId(subscriptionId)
                .action("CANCEL")
                .build();

//        CancelSubscriptionResponse response = httpService.executePost(url, headers,
//                request, new TypeReference<>() {
//                });
//
//        log.info("Cancel Subscription response details : {} ", response.getSubscriptionStatus());

    }
}
