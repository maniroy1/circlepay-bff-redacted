package com.tapup.user_bff.scheduler;

import com.tapup.user_bff.model.Settlement;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.repository.SettlementRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.service.SmsService;
import com.tapup.user_bff.service.FirebaseNotificationService;
import com.tapup.user_bff.utils.EmailService;
import com.tapup.user_bff.utils.SettlementExcelService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;

@Component
@Slf4j
@ConditionalOnProperty(name = "scheduler.daily-lender-settlement.enabled", havingValue = "true", matchIfMissing = false)
public class DailyLenderSettlementScheduler {

    private final SettlementRepository settlementRepository;
    private final UserRepository userRepository;
    private final SettlementExcelService settlementExcelService;
    private final EmailService emailService;
    private final SmsService smsService;
    private final FirebaseNotificationService firebaseNotificationService;

    @Autowired
    public DailyLenderSettlementScheduler(SettlementRepository settlementRepository,
                                        UserRepository userRepository,
                                        SettlementExcelService settlementExcelService,
                                        EmailService emailService,
                                        SmsService smsService,
                                        FirebaseNotificationService firebaseNotificationService) {
        this.settlementRepository = settlementRepository;
        this.userRepository = userRepository;
        this.settlementExcelService = settlementExcelService;
        this.emailService = emailService;
        this.smsService = smsService;
        this.firebaseNotificationService = firebaseNotificationService;
    }

    // Runs every 30 minutes
    //@Scheduled(cron = "0 43 22 * * *", zone = "Asia/Kolkata")
    //@Scheduled(cron = "0 30 10 * * *", zone = "Asia/Kolkata")
    @Scheduled(cron = "0 */30 * * * *", zone = "Asia/Kolkata")
    public void fetchDistinctLenderIdsForPreviousDay() {
        log.info("Daily Lender Settlement Scheduler started (runs every 30 minutes)...");

        log.info("Processing settlements where email has not been sent...");

        try {
            List<Long> distinctLenderIds = settlementRepository.findDistinctLenderIdsWithEmailNotSent();
            log.info("Found {} distinct lender IDs with email not sent", distinctLenderIds.size());

            if (distinctLenderIds.isEmpty()) {
                log.info("No settlements found with email not sent");
                return;
            }

            // Process each lender
            for (Long lenderId : distinctLenderIds) {
                processLenderSettlements(lenderId);
            }

        } catch (Exception ex) {
            log.error("Error occurred in Daily Lender Settlement Scheduler: {}", 
                    ex.getMessage(), ex);
        }

        log.info("Daily Lender Settlement Scheduler completed.");
    }

    private void processLenderSettlements(Long lenderId) {
        try {
            log.info("Processing settlements for lender ID: {} where email not sent", lenderId);

            // Fetch lender details
            Optional<User> lenderOpt = userRepository.findById(lenderId);
            if (!lenderOpt.isPresent()) {
                log.warn("Lender not found for ID: {}", lenderId);
                return;
            }

            User lender = lenderOpt.get();
            if (!StringUtils.hasText(lender.getEmail())) {
                log.warn("No email address found for lender ID: {}", lenderId);
                return;
            }

            // Fetch settlements for this lender where email not sent
            List<Settlement> settlements = settlementRepository.findByLenderIdWithEmailNotSent(lenderId);
            if (settlements.isEmpty()) {
                log.warn("No settlements found for lender ID: {} where email not sent", lenderId);
                return;
            }

            log.info("Found {} settlements for lender ID: {} where email not sent", settlements.size(), lenderId);

            // Use previous date for filename and processing (settlements are till previous day)
            LocalDate previousDate = LocalDate.now().minusDays(1);
            
            // Generate Excel file
            byte[] excelData = settlementExcelService.generateSettlementsExcel(settlements, lenderId, previousDate);
            String fileName = settlementExcelService.generateFileName(lenderId, previousDate);

            // Calculate totals for email template
            BigDecimal totalAmount = settlements.stream()
                    .map(Settlement::getSettlementAmount)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            // Prepare email template data
            Map<String, Object> templateModel = new HashMap<>();
            templateModel.put("supplierName", getLenderName(lender));
            templateModel.put("previousDate", previousDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            templateModel.put("totalTransactions", settlements.size());
            templateModel.put("totalAmount", String.format("%.2f", totalAmount));

            // Send email with attachment and BCC
            String subject = String.format("Settlement Report - %s", previousDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            
            // Add 2 random emails as BCC
            String[] bccEmails = {"ops@example.com", "admin@example.com"};
            
            emailService.sendEmailWithTemplateAndAttachment(
                    lender.getEmail(),
                    subject,
                    "supplier-settlement",
                    templateModel,
                    fileName,
                    excelData,
                    "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                    bccEmails
            );

            log.info("Successfully sent settlement report to lender ID: {} at email: {}", lenderId, lender.getEmail());
            
            // Send SMS notification to lender about payment settlement
            try {
                if (StringUtils.hasText(lender.getPhoneNumber())) {
                    String accountNumber = "your account";
                    if (StringUtils.hasText(lender.getBeneficiaryAccountNumber())) {
                        String fullAccountNumber = lender.getBeneficiaryAccountNumber();
                        if (fullAccountNumber.length() > 4) {
                            // Mask all characters except last 4 digits
                            String maskedPart = "X".repeat(fullAccountNumber.length() - 4);
                            String lastFourDigits = fullAccountNumber.substring(fullAccountNumber.length() - 4);
                            accountNumber = maskedPart + lastFourDigits;
                        } else {
                            // If account number is 4 characters or less, mask all but show last character
                            accountNumber = "X".repeat(Math.max(0, fullAccountNumber.length() - 1)) + 
                                          (!fullAccountNumber.isEmpty() ? fullAccountNumber.substring(fullAccountNumber.length() - 1) : "");
                        }
                    }
                    
                    boolean smsResult = smsService.paymentSettledSupplierOwnerSms(
                        lender.getPhoneNumber(),
                        totalAmount,
                        accountNumber,
                        null // URL will default to circlepay.in
                    );
                    
                    if (smsResult) {
                        log.info("Successfully sent settlement SMS to lender ID: {} at phone: {}", 
                                lenderId, lender.getPhoneNumber());
                    } else {
                        log.warn("Failed to send settlement SMS to lender ID: {} at phone: {}", 
                                lenderId, lender.getPhoneNumber());
                    }
                    
                    // Send Firebase notification to lender (settlement SMS - no specific loan involved)
                    try {
                        firebaseNotificationService.sendFcm(
                            lenderId,
                            "Amount settled",
                            "₹" + totalAmount + " deposited to a/c " + accountNumber + " for payment from circlepay.",
                            null, // no specific transaction screen
                            null  // no params since no specific loan
                        );
                        log.info("Firebase notification sent to lender {}", lenderId);
                    } catch (Exception fcmEx) {
                        log.error("Error sending Firebase notification to lender: {}", fcmEx.getMessage(), fcmEx);
                    }
                } else {
                    log.warn("No phone number found for lender ID: {}, skipping SMS notification", lenderId);
                }
            } catch (Exception smsEx) {
                log.error("Error sending settlement SMS to lender ID: {} at phone: {}: {}", 
                        lenderId, lender.getPhoneNumber(), smsEx.getMessage(), smsEx);
            }
            
            // Mark all settlements as email sent
            for (Settlement settlement : settlements) {
                settlement.setEmailSent(true);
            }

            settlementRepository.saveAll(settlements);
            log.info("Marked {} settlements as email sent for lender ID: {}", settlements.size(), lenderId);

        } catch (Exception ex) {
            log.error("Error Email processing settlements for lender ID: {}: {}",
                    lenderId, ex.getMessage(), ex);
        }
    }

    private String getLenderName(User lender) {
        StringBuilder name = new StringBuilder();
        if (StringUtils.hasText(lender.getFirstName())) {
            name.append(lender.getFirstName());
        }
        if (StringUtils.hasText(lender.getLastName())) {
            if (name.length() > 0) {
                name.append(" ");
            }
            name.append(lender.getLastName());
        }
        if (name.length() == 0 && StringUtils.hasText(lender.getBusinessName())) {
            name.append(lender.getBusinessName());
        }
        if (name.length() == 0) {
            name.append("Lender");
        }
        return name.toString();
    }
}