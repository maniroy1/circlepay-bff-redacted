package com.tapup.user_bff.scheduler;

import com.tapup.user_bff.service.TransactionService;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.Map;

@Slf4j
@Component
@ConditionalOnProperty(name = "scheduler.paid-payment-report.enabled", havingValue = "true", matchIfMissing = false)
public class PaidPaymentReportScheduler {

    private final TransactionService transactionService;
    private final EmailService emailService;

    @Autowired
    public PaidPaymentReportScheduler(TransactionService transactionService, EmailService emailService) {
        this.transactionService = transactionService;
        this.emailService = emailService;
    }

    @Scheduled(cron = "0 00 17 * * *", zone = "Asia/Kolkata") // Run every day at 7 PM IST
   // @Scheduled(cron = "0 50 2 * * *", zone = "Asia/Kolkata") // Run every day at 12:15 AM IST
    public void generateAndEmailPaidPaymentReport() {
        log.info("PaidPaymentReportScheduler: Starting daily paid payment report generation at 7:30 PM");

        try {
            // Prepare parameters for the report
            LocalDate previousDate = LocalDate.now().minusDays(1);
            DateTimeFormatter formatter = DateTimeFormatter.ofPattern("yyyy-MM-dd");
            
            Map<String, Object> params = new HashMap<>();
            params.put("status", "PAID");
            params.put("settlementReference.notnull", "false");
            params.put("updatedDateExpected.eq", previousDate.format(formatter));

            log.info("PaidPaymentReportScheduler: Generating report for date: {}", previousDate.format(formatter));

            // Download the paid payments report
            ByteArrayInputStream reportStream = transactionService.downloadPaidPayments(params);

            // Generate email subject and body
            String emailSubject = String.format("Daily Paid Payment Report - %s", previousDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            String emailBody = String.format(
                "Dear Team,\n\n" +
                "Please find attached the daily paid payment report for %s.\n\n" +
                "This report contains all paid payments with unsettled references for the specified date.\n\n" +
                "Best regards,\n" +
                "CirclePay System",
                previousDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy"))
            );

            // Generate filename
            String fileName = String.format("paid_payment_report_%s.xlsx", previousDate.format(DateTimeFormatter.ofPattern("dd_MM_yyyy")));

            // Send email with attachment to admin@example.com with ops@example.com in CC
            emailService.sendEmailWithAttachment(
                "admin@example.com",
                "ops@example.com",
                emailSubject,
                emailBody,
                reportStream,
                fileName,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            );

            log.info("PaidPaymentReportScheduler: Successfully generated and emailed paid payment report for date: {}", 
                    previousDate.format(formatter));

        } catch (Exception e) {
            log.error("PaidPaymentReportScheduler: Error occurred while generating or emailing paid payment report: ", e);
        }
    }
}