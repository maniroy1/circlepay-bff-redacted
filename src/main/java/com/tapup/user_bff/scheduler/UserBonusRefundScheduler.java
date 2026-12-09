package com.tapup.user_bff.scheduler;

import com.tapup.user_bff.app_enum.BonusStatus;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.program.UserBonus;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.repository.UserBonusRepository;
import com.tapup.user_bff.utils.EmailService;
import lombok.extern.slf4j.Slf4j;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Optional;

@Slf4j
@Component
@ConditionalOnProperty(name = "scheduler.user-bonus-refund.enabled", havingValue = "true", matchIfMissing = false)
public class UserBonusRefundScheduler {

    private final UserBonusRepository userBonusRepository;
    private final LoansRepository loansRepository;
    private final EmailService emailService;

    @Autowired
    public UserBonusRefundScheduler(UserBonusRepository userBonusRepository,
                                   LoansRepository loansRepository,
                                   EmailService emailService) {
        this.userBonusRepository = userBonusRepository;
        this.loansRepository = loansRepository;
        this.emailService = emailService;
    }

    @Scheduled(cron = "0 */30 * * * *", zone = "Asia/Kolkata") // Run every 30 minutes
    public void processUserBonusRefunds() {
        log.info("UserBonusRefundScheduler: Starting 30-minute user bonus refund processing");

        try {
            LocalDate today = LocalDate.now();
            
            // Fetch today's UserBonus that are ACTIVE, scratched and created today
            List<UserBonus> activeScratchedBonuses = userBonusRepository.findTodaysActiveScratchedBonuses(today, BonusStatus.ACTIVE);
            
            if (activeScratchedBonuses.isEmpty()) {
                log.info("UserBonusRefundScheduler: No active scratched user bonuses found for processing today");
                return;
            }

            log.info("UserBonusRefundScheduler: Found {} active scratched user bonuses to process", activeScratchedBonuses.size());

            // Process each user bonus
            List<BonusRefundData> refundDataList = new ArrayList<>();
            for (UserBonus userBonus : activeScratchedBonuses) {
                try {
                    BonusRefundData refundData = processUserBonus(userBonus);
                    if (refundData != null && refundData.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                        refundDataList.add(refundData);
                        // Mark as processed
                        userBonus.setBonusStatus(BonusStatus.USED);  // TRANSFERRED
                        userBonusRepository.save(userBonus);
                        log.info("UserBonusRefundScheduler: Processed user bonus ID: {} for loan ID: {}", 
                                userBonus.getId(), userBonus.getLoanId());
                    }
                } catch (Exception e) {
                    log.error("UserBonusRefundScheduler: Error processing user bonus ID: {} for loan ID: {}", 
                            userBonus.getId(), userBonus.getLoanId(), e);
                }
            }

            // Generate and send Excel report if there are refunds to process
            if (!refundDataList.isEmpty()) {
                generateAndEmailRefundReport(refundDataList, today);
                log.info("UserBonusRefundScheduler: Successfully processed {} bonus refunds and sent email report", 
                        refundDataList.size());
            } else {
                log.info("UserBonusRefundScheduler: No valid bonus refund data found to report");
            }

        } catch (Exception e) {
            log.error("UserBonusRefundScheduler: Error occurred during user bonus refund processing: ", e);
        }
    }

    private BonusRefundData processUserBonus(UserBonus userBonus) {
        try {
            // Fetch loan by loanId
            Optional<Loans> optionalLoan = loansRepository.findById(userBonus.getLoanId());
            if (optionalLoan.isEmpty()) {
                log.warn("UserBonusRefundScheduler: Loan not found for ID: {}", userBonus.getLoanId());
                return null;
            }

            Loans loan = optionalLoan.get();

            log.info("UserBonusRefundScheduler: Loan ID: {}, Bonus Amount: {}, UPI: {}", 
                    loan.getId(), userBonus.getAmount(), loan.getBorrowerUpi());

            return new BonusRefundData(loan.getId(), userBonus.getAmount(), loan.getBorrowerUpi());

        } catch (Exception e) {
            log.error("UserBonusRefundScheduler: Error processing loan ID: {}", userBonus.getLoanId(), e);
            return null;
        }
    }

    private void generateAndEmailRefundReport(List<BonusRefundData> refundDataList, LocalDate reportDate) {
        try {
            // Create Excel workbook
            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("bonusRefundSheet");

            // Create header row
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);

            Cell headerCell1 = headerRow.createCell(0);
            headerCell1.setCellValue("loanid");
            headerCell1.setCellStyle(headerStyle);

            Cell headerCell2 = headerRow.createCell(1);
            headerCell2.setCellValue("total_amount");
            headerCell2.setCellStyle(headerStyle);

            Cell headerCell3 = headerRow.createCell(2);
            headerCell3.setCellValue("upi");
            headerCell3.setCellStyle(headerStyle);

            // Add data rows
            int rowNum = 1;
            for (BonusRefundData refundData : refundDataList) {
                Row row = sheet.createRow(rowNum++);
                row.createCell(0).setCellValue(refundData.getLoanId());
                row.createCell(1).setCellValue(refundData.getAmount().doubleValue());
                row.createCell(2).setCellValue(refundData.getUpi() != null ? refundData.getUpi() : "");
            }

            // Auto-size columns
            for (int i = 0; i < 3; i++) {
                sheet.autoSizeColumn(i);
            }

            // Convert to ByteArrayInputStream
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            workbook.close();
            ByteArrayInputStream reportStream = new ByteArrayInputStream(outputStream.toByteArray());

            // Generate email subject and body
            String emailSubject = String.format("User Bonus Refund Report - %s", 
                    reportDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            String emailBody = String.format(
                "Dear Team,\n\n" +
                "Please find attached the user bonus refund report for %s.\n\n" +
                "This report contains %d active scratched user bonuses with their corresponding amounts that need to be refunded.\n\n" +
                "Total refunds to process: %d\n" +
                "Report generated at: %s\n\n" +
                "Best regards,\n" +
                "CirclePay System",
                reportDate.format(DateTimeFormatter.ofPattern("dd MMM yyyy")),
                refundDataList.size(),
                refundDataList.size(),
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd MMM yyyy HH:mm"))
            );

            // Generate filename
            String fileName = String.format("user_bonus_refund_report_%s.xlsx", 
                    LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd_MM_yyyy_HH_mm")));

            // Send email with attachment to both emails
            emailService.sendEmailWithAttachment(
                "admin@example.com",
                "ops@example.com",
                emailSubject,
                emailBody,
                reportStream,
                fileName,
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"
            );

            log.info("UserBonusRefundScheduler: Successfully generated and emailed bonus refund report for {} refunds", 
                    refundDataList.size());

        } catch (IOException e) {
            log.error("UserBonusRefundScheduler: Error generating Excel report: ", e);
        } catch (Exception e) {
            log.error("UserBonusRefundScheduler: Error sending email report: ", e);
        }
    }

    // Inner class to hold refund data
    private static class BonusRefundData {
        private final Long loanId;
        private final BigDecimal amount;
        private final String upi;

        public BonusRefundData(Long loanId, BigDecimal amount, String upi) {
            this.loanId = loanId;
            this.amount = amount;
            this.upi = upi;
        }

        public Long getLoanId() {
            return loanId;
        }

        public BigDecimal getAmount() {
            return amount;
        }

        public String getUpi() {
            return upi;
        }
    }
}