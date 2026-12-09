package com.tapup.user_bff.service;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.dto.setu.auth.SetuAuthRequest;
import com.tapup.user_bff.dto.setu.auth.SetuAuthResponse;
import com.tapup.user_bff.dto.setu.biller.SetuBillerListResponse;
import com.tapup.user_bff.dto.setu.biller.SetuBillerResponse;
import com.tapup.user_bff.dto.setu.category.SetuCategoryListResponse;
import com.tapup.user_bff.dto.setu.category.SetuCategoryResponse;
import com.tapup.user_bff.model.BillCategory;
import com.tapup.user_bff.model.UtilityBillAttribute;
import com.tapup.user_bff.repository.BillCategoryRepository;
import com.tapup.user_bff.repository.UtilityBillAttributeRepository;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.http.*;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.client.RestTemplate;
import org.springframework.web.util.UriComponentsBuilder;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

@Slf4j
@Service
@RequiredArgsConstructor
public class SetuService {

    private final RestTemplate restTemplate;
    private final RedisTemplate<String, String> redisTemplate;
    private final BillCategoryRepository billCategoryRepository;
    private final UtilityBillAttributeRepository utilityBillAttributeRepository;
    private final ObjectMapper objectMapper;
    private static final String SETU_TOKEN_KEY = "setu:auth:token";

    @Value("${setu.api.base-url}")
    private String baseUrl;

    @Value("${setu.api.client-id}")
    private String clientId;

    @Value("${setu.api.client-secret}")
    private String clientSecret;

    @Value("${setu.api.partner-id}")
    private String setuPartnerId;

    private String getThreeMonthsAgoDate() {
        LocalDate threeMonthsAgo = LocalDate.now().minusMonths(3);
        return threeMonthsAgo.format(DateTimeFormatter.ofPattern("yyyy/MM/dd"));
    }

    public String getEmailQuery() {
        String threeMonthsAgo = getThreeMonthsAgoDate();
        return "subject:(electricity bill OR power bill OR utility bill OR Wi-Fi) " +
               "OR from:(electricity@ OR power@ OR utility@ OR billing@ OR ebill@) " +
               "after:" + threeMonthsAgo;
    }

    private String getAuthToken() {
        String token = redisTemplate.opsForValue().get(SETU_TOKEN_KEY);
        if (token == null) {
            SetuAuthRequest request = new SetuAuthRequest();
            request.setClientId(clientId);
            request.setSecret(clientSecret);

            String url = UriComponentsBuilder.fromHttpUrl(baseUrl)
                    .path("/api/v2/auth/token")
                    .build()
                    .toUriString();

            HttpHeaders headers = new HttpHeaders();
            headers.setContentType(MediaType.APPLICATION_JSON);

            HttpEntity<SetuAuthRequest> entity = new HttpEntity<>(request, headers);

            ResponseEntity<SetuAuthResponse> response = restTemplate.exchange(
                    url,
                    HttpMethod.POST,
                    entity,
                    SetuAuthResponse.class
            );

            if (response.getBody() != null && response.getBody().isSuccess()) {
                token = response.getBody().getToken();
                // Store token in Redis with expiry time (90% of the actual expiry)
                long expirySeconds = response.getBody().getExpiresIn() * 9 / 10;
                redisTemplate.opsForValue().set(SETU_TOKEN_KEY, token, expirySeconds, TimeUnit.SECONDS);
                log.info("Setu auth token stored in Redis with expiry of {} seconds", expirySeconds);
            } else {
                throw new RuntimeException("Failed to obtain Setu authentication token");
            }
        }
        return token;
    }

    public SetuCategoryListResponse getCategories() {

        String url = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .path("/api/v2/bbps/categories")
                .build()
                .toUriString();

        HttpHeaders headers = createSetuHeaders();
        HttpEntity<?> entity = new HttpEntity<>(headers);

        SetuCategoryListResponse response = restTemplate.exchange(
                url,
                HttpMethod.GET,
                entity,
                SetuCategoryListResponse.class
        ).getBody();

        if (response != null && response.getData() != null && response.getData().getCategories() != null) {

            log.info("Total Categories fetched : {} ", response.getData().getCategories().size());

            for (SetuCategoryResponse category : response.getData().getCategories()) {
                // Check if category already exists
                BillCategory billCategory = billCategoryRepository.findByCode(category.getName().toUpperCase())
                        .orElseGet(() -> {
                            BillCategory newCategory = new BillCategory();
                            newCategory.setName(category.getName());
                            newCategory.setCode(category.getName().toUpperCase());
                            newCategory.setBillerCount(category.getBillerCount());
                            newCategory.setIsActive(false);
                            newCategory.setDescription("BBPS bill payment category for " + category.getName().toLowerCase());
                            return billCategoryRepository.save(newCategory);
                        });

                // Get billers for this category
                try {
                    Map<String, String> billerParams = new HashMap<>();
                    billerParams.put("categoryName", category.getName().trim());

                    SetuBillerListResponse billersResponse = getBillers(billerParams, "/api/v2/bbps/billers");
                    boolean toContinue = true;

                    while (billersResponse.getData() != null
                            && !CollectionUtils.isEmpty(billersResponse.getData().getBillers())
                            && toContinue) {

                        for (SetuBillerResponse biller : billersResponse.getData().getBillers()) {

                            log.info("Processing category : {} and biller : {}", category.getName(), biller.getName());

                            try {
                                // Check if biller already exists
                                UtilityBillAttribute existingAttribute = utilityBillAttributeRepository.findBySetuId(biller.getId())
                                        .orElse(null);

                                if (existingAttribute == null) {
                                    // Create new attribute if it doesn't exist
                                    UtilityBillAttribute attribute = new UtilityBillAttribute();
                                    attribute.setBillCategoryId(billCategory.getId());
                                    attribute.setBillerName(biller.getName());
                                    attribute.setSetuId(biller.getId());
                                    attribute.setSetuBillerJson(objectMapper.writeValueAsString(biller));
                                    // Set consumer params
                                    if (biller.getCustomerParams() != null) {
                                        attribute.setConsumerParams(objectMapper.writeValueAsString(biller.getCustomerParams()));
                                    }
                                    utilityBillAttributeRepository.save(attribute);
                                    log.info("Created new utility bill attribute for biller: {} in category: {}", 
                                            biller.getName(), category.getName());
                                } else {
                                    // Update existing attribute
                                    existingAttribute.setBillerName(biller.getName());
                                    existingAttribute.setBillCategoryId(billCategory.getId());
                                    existingAttribute.setSetuBillerJson(objectMapper.writeValueAsString(biller));
                                    // Update consumer params
                                    if (biller.getCustomerParams() != null) {
                                        existingAttribute.setConsumerParams(objectMapper.writeValueAsString(biller.getCustomerParams()));
                                    }
                                    utilityBillAttributeRepository.save(existingAttribute);
                                    log.info("Updated existing utility bill attribute for biller: {} in category: {}", 
                                            biller.getName(), category.getName());
                                }
                            } catch (Exception e) {
                                log.error("Error saving biller attribute for biller {}: {}", biller.getName(), e.getMessage());
                            }
                        }

                        if(StringUtils.isNotEmpty(billersResponse.getData().getNextPage()))
                            billersResponse = getBillers(null, billersResponse.getData().getNextPage());
                        else
                            toContinue = false;

                        log.info("Retrieved {} billers for category: {}",
                                billersResponse.getData().getBillers().size(),
                                category.getName());
                    }
                } catch (Exception e) {
                    log.error("Error fetching billers for category {}: {}", category.getName(), e.getMessage());
                }
            }
        }

        return response;
    }

    public SetuBillerListResponse getBillers(Map<String, String> billerParams, String billerUrl) {
        UriComponentsBuilder builder = UriComponentsBuilder.fromHttpUrl(baseUrl)
                .path(billerUrl);

        // Add all parameters from the map
        if (!CollectionUtils.isEmpty(billerParams)) {
            billerParams.forEach(builder::queryParam);
        }

        String url = builder.build().toUriString();

        log.info("Getting billers url : {} ", url);

        HttpHeaders headers = createSetuHeaders();
        HttpEntity<?> entity = new HttpEntity<>(headers);
        ResponseEntity<String> response = null ;

        try {
             response = restTemplate.exchange(
                    url,
                    HttpMethod.GET,
                    entity,
                    String.class
            );
            
            return objectMapper.readValue(response.getBody(), SetuBillerListResponse.class);
        } catch (Exception e) {
            log.info("Raw response from Setu API: {}", response.getBody());
            log.error("Error fetching billers: {}", e.getMessage(), e);
            throw new RuntimeException("Error fetching billers: " + e.getMessage(), e);
        }
    }

    private HttpHeaders createSetuHeaders() {
        String token = redisTemplate.opsForValue().get(SETU_TOKEN_KEY);
        if (token == null) {
            token = getAuthToken();
        }

        HttpHeaders headers = new HttpHeaders();
        headers.setBearerAuth(token);
        headers.set("X-PARTNER-ID", setuPartnerId);
        return headers;
    }
} 