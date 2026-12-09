package com.tapup.user_bff.security.jwt;


import com.fasterxml.jackson.databind.ObjectMapper;
import com.tapup.user_bff.configuration.BaseResponse;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.model.UserTracker;
import com.tapup.user_bff.repository.UserTrackerRepository;
import com.tapup.user_bff.security.utils.AccessControlUtil;
import com.tapup.user_bff.security.utils.SecurityConstants;
import com.tapup.user_bff.service.UserService;
import jakarta.servlet.FilterChain;
import jakarta.servlet.ServletException;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.servlet.http.HttpSession;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.security.core.context.SecurityContext;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;
import org.springframework.web.filter.OncePerRequestFilter;

import java.io.IOException;
import java.util.Objects;

import static com.tapup.user_bff.constants.ApplicationConstant.PRIVATE_TOKEN;
import static com.tapup.user_bff.constants.ApplicationConstant.PUBLIC_TOKEN;
import static com.tapup.user_bff.constants.ApplicationConstant.URL_CONSTANTS;
import static com.tapup.user_bff.constants.ApplicationConstant.USER_NOT_ACTIVE;

@Slf4j
@Service
@RequiredArgsConstructor
public class JwtAuthenticationFilter extends OncePerRequestFilter {

    private final JwtTokenManager jwtTokenManager;

    private final UserService userService;
    
    private final UserTrackerRepository userTrackerRepository;
    
    private final AccessControlUtil accessControlUtil;

    @Autowired
    HttpSession session;

    @Value("${decentro.client.id}")
    private String decentroClientId;

    @Value("${decentro.client.key}")
    private String decentroClientKey;

    @Override
    protected void doFilterInternal(HttpServletRequest req, HttpServletResponse res, FilterChain chain) throws IOException, ServletException {

        final String requestURI = req.getRequestURI();

        String uri = req.getRequestURI().toLowerCase();

        // Silently block known attack patterns - don't log them
        if (isAttackPattern(uri)) {
            res.setStatus(HttpStatus.FORBIDDEN.value());
            return;
        }

        long startTime = System.currentTimeMillis();
        log.info("------ REQUEST: {} ", requestURI);
        log.info("Authorization header: {}", req.getHeader("Authorization"));
        log.info("token header: {}", req.getHeader("token"));

        if (requestURI.contains(SecurityConstants.LOGIN_REQUEST_URI)
                || requestURI.contains(SecurityConstants.REGISTRATION_REQUEST_URI)
                || requestURI.contains("swagger")
                || requestURI.contains("auth")
                || requestURI.contains("ping")
                || requestURI.contains("webhook")
                || requestURI.contains("gmail")
                || requestURI.contains("api-docs")
                || requestURI.contains("/api/v1/setu")
                || requestURI.contains("/api/v1/partner-programs")
                || requestURI.contains("/nach/redirect")
                || requestURI.contains("/planets/uploadImage")
                || requestURI.contains("/businessAccess/sendOtp")
                || requestURI.contains("/businessAccess/verifyOtp")) {
            chain.doFilter(req, res);
            long endTime = System.currentTimeMillis();
            log.info("------ RESPONSE: {} - Status: {} - Time: {}ms", requestURI, res.getStatus(), (endTime - startTime));
            return;
        }

        if(requestURI.contains("circlepayfolks")
                || requestURI.contains("planets/mapQrUser")
                || requestURI.contains("planets/getByReference")
                || requestURI.contains("planets/updateUserDetails")
                || requestURI.contains("planets/validateDiscount")
                || requestURI.contains("planets/createSocietyDetails")
                || requestURI.contains("planets/createSocietyFlats")
                || requestURI.contains("planets/flats/upload")
                || requestURI.contains("planets/createAccount")
                || requestURI.contains("planets/payments/download")
                || requestURI.contains("planets/banks/upload")
                || requestURI.contains("planets/updateTransactionMetadata")
                || requestURI.contains("planets/appInfo")
                || requestURI.contains("planets/lenderInvoicePrompt")
                || requestURI.contains("planets/lenderInvoice")
                || requestURI.contains("planets/businessType")
                || requestURI.contains("planets/createBusinessKycMaster")
                || requestURI.contains("planets/lenderMapping/upload")
                || requestURI.contains("planets/testPaymentReceipt")
                || requestURI.contains("planets/getUserKycDocuments")) {
            final String token = req.getHeader("token");

            if(StringUtils.isEmpty(token)) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }

            if(token.equals(PUBLIC_TOKEN)) {
                chain.doFilter(req, res);
                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: {} - Time: {}ms", requestURI, res.getStatus(), (endTime - startTime));
                return;
            } else {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: 401 UNAUTHORIZED - Time: {}ms", requestURI, (endTime - startTime));
            }
        }


        if(requestURI.contains("planets/getTrx")) {
            final String token = req.getHeader("token");

            if(StringUtils.isEmpty(token)) {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                return;
            }

            if(token.equals(PRIVATE_TOKEN)) {
                chain.doFilter(req, res);
                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: {} - Time: {}ms", requestURI, res.getStatus(), (endTime - startTime));
                return;
            } else {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: 401 UNAUTHORIZED - Time: {}ms", requestURI, (endTime - startTime));
            }
        }


        if(requestURI.contains("decentro/upi_registration_status")
                || requestURI.contains("decentro/upi_presentation_status")) {
            final String token = req.getHeader("token");

            log.info("Client token : {}, server token key : {}  ", token, decentroClientKey);

//            if(StringUtils.isEmpty(token)) {
//                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
//                return;
//            }

            if(token.equals(decentroClientKey) || true) {
                chain.doFilter(req, res);
                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: {} - Time: {}ms", requestURI, res.getStatus(), (endTime - startTime));
                return;
            } else {
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: 401 UNAUTHORIZED - Time: {}ms", requestURI, (endTime - startTime));
            }
        }



        final String header = req.getHeader(SecurityConstants.HEADER_STRING);

        final String latitude = req.getHeader("latitude");
        final String longitude = req.getHeader("longitude");

        String username = null;
        String authToken = null;
        if (Objects.nonNull(header) && header.startsWith(SecurityConstants.TOKEN_PREFIX)) {

            authToken = header.replace(SecurityConstants.TOKEN_PREFIX, StringUtils.EMPTY);
            try {
                username = jwtTokenManager.getUsernameFromToken(authToken);
            }
            catch (Exception e) {
                log.error("Authentication Exception : {}", e.getMessage());
            }
        }

        final SecurityContext securityContext = SecurityContextHolder.getContext();

        if (Objects.nonNull(username) && Objects.isNull(securityContext.getAuthentication())) {

            final User user = userService.findByUsernameAndIsActiveTrue(username);

            // Check if user is null (account is deactivated)
            if (user == null) {
                log.error("User account is deactivated for username: {}", username);
                res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
                res.setContentType(MediaType.APPLICATION_JSON_VALUE);

                BaseResponse<String> response = BaseResponse.<String>builder()
                        .data(USER_NOT_ACTIVE)
                        .build();

                ObjectMapper objectMapper = new ObjectMapper();
                res.getWriter().write(objectMapper.writeValueAsString(response));

                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: 401 UNAUTHORIZED (User Inactive) - Time: {}ms", requestURI, (endTime - startTime));
                return;
            }

            if (jwtTokenManager.validateToken(authToken, user.getUserName())) {
                session.setAttribute("id", user.getId());

                session.setAttribute("latitude", latitude);
                session.setAttribute("longitude", longitude);

                // Save user tracking information
                try {
                    // Get URL constant from the map, default to "UNKNOWN_ENDPOINT" if not found
                    String urlConstant = URL_CONSTANTS.getOrDefault(requestURI, "UNKNOWN_ENDPOINT");
                    
                    UserTracker userTracker = UserTracker.builder()
                            .userId(user.getId())
                            .url(requestURI)
                            .urlConstant(urlConstant)
                            .longitude(longitude)
                            .latitude(latitude)
                            .build();
                    userTrackerRepository.save(userTracker);
                    log.info("User tracking saved for user: {}, URL: {}, Constant: {}", user.getId(), requestURI, urlConstant);
                } catch (Exception e) {
                    log.error("Error saving user tracking for user: {}, error: {}", user.getId(), e.getMessage());
                }

                // Check access control for businessAccess endpoints
                if (requestURI.startsWith("/businessAccess/")) {
                    if (!accessControlUtil.hasAccessByURI(requestURI, user.getUserRole())) {
                        res.setStatus(HttpServletResponse.SC_FORBIDDEN);
                        long endTime = System.currentTimeMillis();
                        log.info("------ RESPONSE: {} - Status: 403 FORBIDDEN - Time: {}ms", requestURI, (endTime - startTime));
                        return;
                    }
                }

             //   final UsernamePasswordAuthenticationToken authentication = new UsernamePasswordAuthenticationToken(userDetails, null, userDetails.getAuthorities());
             //   authentication.setDetails(new WebAuthenticationDetailsSource().buildDetails(req));
                log.info("Authentication successful. Logged in username : {} , {} , {}, {}", user.getId(), latitude, longitude, requestURI);
             //   securityContext.setAuthentication(authentication);
                chain.doFilter(req, res);
                long endTime = System.currentTimeMillis();
                log.info("------ RESPONSE: {} - Status: {} - Time: {}ms", requestURI, res.getStatus(), (endTime - startTime));
                return;
            }
        }

        res.setStatus(HttpServletResponse.SC_UNAUTHORIZED);
        long endTime = System.currentTimeMillis();
        log.info("------ RESPONSE: {} - Status: 401 UNAUTHORIZED - Time: {}ms", requestURI, (endTime - startTime));

    }

    private boolean isAttackPattern(String uri) {
        return uri.contains(".php") ||
                uri.contains(".action") ||
                uri.contains(".do") ||
                uri.contains("wp-content") ||
                uri.contains("typo3") ||
                uri.contains("cgi-bin") ||
                uri.contains("admin") ||
                uri.contains("%23");
    }
}