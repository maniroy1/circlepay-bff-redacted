package com.tapup.user_bff.service;

import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.app_enum.PartnerEnum;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.HttpService;
import com.tapup.user_bff.dto.cashfree.request.CreatePlanRequest;
import com.tapup.user_bff.dto.cashfree.request.newRequest.CreatePlanNewRequest;
import com.tapup.user_bff.dto.cashfree.response.CreatePlanResponse;
import com.tapup.user_bff.dto.cashfree.response.newResponse.CreatePlanNewResponse;
import com.tapup.user_bff.dto.request.NachConnectRequest;
import com.tapup.user_bff.dto.request.ScheduleRequest;
import com.tapup.user_bff.model.mongo.PlanDetails;
import lombok.extern.slf4j.Slf4j;
import okhttp3.Headers;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;

import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.UUID;

import static com.tapup.user_bff.constants.ApplicationConstant.CHARGE_LIMIT;
import static com.tapup.user_bff.constants.ApplicationConstant.NACH_CHARGE_LIMIT;

@Slf4j
@Service
public class PlanDetailsService {

    private final HttpService httpService;

    @Value("${cashfree.createplan.url}")
    private String cashFreeCreatePlanUrl;

    @Value("${cashfree.createplan.new.url}")
    private String cashFreeCreatePlanNewUrl;

    @Value("${cashfree.client.id}")
    private String cashFreeClientId;

    @Value("${cashfree.client.secret}")
    private String cashFreeClientSecret;



    @Autowired
    public PlanDetailsService(HttpService httpService) {
        this.httpService = httpService;
    }

    public PlanDetails createCashfreePlan(ScheduleRequest scheduleRequest) throws ApplicationException, ParseException {
        CreatePlanRequest request = CreatePlanRequest.builder()
                .planId(UUID.randomUUID().toString())
                .planName("On Demand Plan")
                .maxAmount(scheduleRequest.getAmount() > 15000D ? 15000D : scheduleRequest.getAmount())
                .type("ON_DEMAND")
                .build();

        String url = cashFreeCreatePlanUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type","application/json");
        Headers headers = builder.build();

        CreatePlanResponse response =  httpService.executePost(url, headers,
                request, new TypeReference<>() {
                });

        if(response == null || (!response.getStatus().equalsIgnoreCase("OK") ) )
            throw new ApplicationException("Plan Not created", HttpStatus.INTERNAL_SERVER_ERROR);


        SimpleDateFormat parser = new SimpleDateFormat("yyyy-MM-dd hh:mm:ss");
        Date date = parser.parse(response.getData().getAddedOn());

        PlanDetails planDetails = PlanDetails.builder()
                .planId(response.getData().getPlanId())
                .planName(response.getData().getPlanName())
                .paymentPartner(PartnerEnum.CASHFREE)
                .type(response.getData().getType())
                .currency(response.getData().getCurrency())
                .maxAmount(response.getData().getMaxAmount())
                .maxCycles(response.getData().getMaxCycles())
                .description(response.getData().getDescription())
                .isActive(response.getData().getIsActive())
                .addedOn(date)
                .createdAt(new Date())
                .updatedAt(new Date())
                .build();

        return planDetails;
    }


    public PlanDetails createCashfreeNewPlan(ScheduleRequest scheduleRequest, boolean isNach) throws ApplicationException, ParseException {

        Double maxAmount = scheduleRequest.getAmount() > CHARGE_LIMIT ? CHARGE_LIMIT : scheduleRequest.getAmount();
        if(isNach)
            maxAmount = NACH_CHARGE_LIMIT;


        CreatePlanRequest request = CreatePlanRequest.builder()
                .planId(UUID.randomUUID().toString())
                .planName("On Demand Plan")
                .maxAmount(maxAmount)
                .type("ON_DEMAND")
                .build();

        CreatePlanNewRequest newRequest = CreatePlanNewRequest.builder()
                .planId(UUID.randomUUID().toString())
                .planName("On Demand Plan")
                .planMaxAmount(maxAmount)
                .planType("ON_DEMAND")
                .planCurrency("INR")
                .planMaxCycles(100000)
                .build();

        String url = cashFreeCreatePlanNewUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("x-api-version", "2023-08-01");
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type","application/json");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        log.info("plan request : {} ", newRequest.toString());

        CreatePlanNewResponse response =  httpService.executePost(url, headers,
                newRequest, new TypeReference<>() {
                });

        log.info("Create CashFree plan response : {} ", response);

        if(response == null || StringUtils.isEmpty(response.getPlanStatus()))
            throw new ApplicationException("Plan Not created", HttpStatus.INTERNAL_SERVER_ERROR);


        PlanDetails planDetails = PlanDetails.builder()
                .planId(response.getPlanId())
                .planName(response.getPlanName())
                .paymentPartner(PartnerEnum.CASHFREE)
                .type(response.getPlanType())
                .currency(response.getPlanCurrency())
                .maxAmount(response.getPlanMaxAmount())
                .maxCycles(response.getPlanMaxCycles())
                .isActive(response.getPlanStatus().equalsIgnoreCase("ACTIVE"))
                .createdAt(new Date())
                .updatedAt(new Date())
                .build();

        return planDetails;
    }

    public PlanDetails createCashfreeNachPlan(NachConnectRequest scheduleRequest) throws ApplicationException, ParseException {

        CreatePlanRequest request = CreatePlanRequest.builder()
                .planId(UUID.randomUUID().toString())
                .planName("On Demand Plan")
                .maxAmount(NACH_CHARGE_LIMIT)
                .type("ON_DEMAND")
                .build();

        CreatePlanNewRequest newRequest = CreatePlanNewRequest.builder()
                .planId(UUID.randomUUID().toString())
                .planName("On Demand Plan")
                .planMaxAmount(NACH_CHARGE_LIMIT)
                .planType("ON_DEMAND")
                .planCurrency("INR")
                .planMaxCycles(100000)
                .build();

        String url = cashFreeCreatePlanNewUrl;

        Headers.Builder builder = new Headers.Builder();
        builder.add("x-api-version", "2023-08-01");
        builder.add("X-Client-Id", cashFreeClientId);
        builder.add("X-Client-Secret", cashFreeClientSecret);
        builder.add("content-type","application/json");
        builder.add("x-request-id",  UUID.randomUUID().toString());
        builder.add("x-idempotency-key",  UUID.randomUUID().toString());
        Headers headers = builder.build();

        try {
            ObjectMapper mapper = new ObjectMapper();
            String requestJson = mapper.writeValueAsString(newRequest);
            log.info("plan request JSON: {}", requestJson);
        } catch (JsonProcessingException e) {
            log.info("plan request : {} ", newRequest.toString());
        }

        CreatePlanNewResponse response =  httpService.executePost(url, headers,
                newRequest, new TypeReference<>() {
                });

        try {
            ObjectMapper mapper = new ObjectMapper();
            String responseJson = mapper.writeValueAsString(response);
            log.info("Create CashFree plan response JSON: {}", responseJson);
        } catch (JsonProcessingException e) {
            log.info("Create CashFree plan response : {} ", response);
        }

        if(response == null || StringUtils.isEmpty(response.getPlanStatus()))
            throw new ApplicationException("Plan Not created", HttpStatus.INTERNAL_SERVER_ERROR);


        PlanDetails planDetails = PlanDetails.builder()
                .planId(response.getPlanId())
                .planName(response.getPlanName())
                .paymentPartner(PartnerEnum.CASHFREE)
                .type(response.getPlanType())
                .currency(response.getPlanCurrency())
                .maxAmount(response.getPlanMaxAmount())
                .maxCycles(response.getPlanMaxCycles())
                .isActive(response.getPlanStatus().equalsIgnoreCase("ACTIVE"))
                .createdAt(new Date())
                .updatedAt(new Date())
                .build();

        return planDetails;
    }

}
