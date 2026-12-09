package com.tapup.user_bff.scheduler;

import com.tapup.user_bff.model.LoanApproval;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.repository.LoanApprovalRepository;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.repository.RepaymentScheduleRepository;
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
@ConditionalOnProperty(name = "scheduler.rejected-paid-refund.enabled", havingValue = "true", matchIfMissing = false)
public class RejectedPaidRefundScheduler {

    private final LoanApprovalRepository loanApprovalRepository;
    private final LoansRepository loansRepository;
    private final RepaymentScheduleRepository repaymentScheduleRepository;
    private final EmailService emailService;

    @Autowired
    public RejectedPaidRefundScheduler(LoanApprovalRepository loanApprovalRepository,
                                     LoansRepository loansRepository,
                                     RepaymentScheduleRepository repaymentScheduleRepository,
                                     EmailService emailService) {
        this.loanApprovalRepository = loanApprovalRepository;
        this.loansRepository = loansRepository;
        this.repaymentScheduleRepository = repaymentScheduleRepository;
        this.emailService = emailService;
    }

    // @Scheduled(cron = "0 0 * * * *", zone = "Asia/Kolkata") // Run every hour
    @Scheduled(cron = "0 */2 * * * *", zone = "Asia/Kolkata") // Run every 2 minutes for testing
    public void processRejectedPaidRefunds() {
        log.info("RejectedPaidRefundScheduler: Starting hourly rejected paid refund processing");

        try {
            LocalDate today = LocalDate.now();
            
            // Fetch today's LoanApprovals that are rejected and need processing
            List<LoanApproval> rejectedApprovals = findRejectedApprovalsToProcess(today);
            
            if (rejectedApprovals.isEmpty()) {
                log.info("RejectedPaidRefundScheduler: No rejected loan approvals found for processing today");
                return;
            }

            log.info("RejectedPaidRefundScheduler: Found {} rejected loan approvals to process", rejectedApprovals.size());

            // Process each rejected approval
            List<RefundData> refundDataList = new ArrayList<>();
            for (LoanApproval loanApproval : rejectedApprovals) {
                try {
                    RefundData refundData = processRejectedLoanApproval(loanApproval);
                    if (refundData != null && refundData.getAmount().compareTo(BigDecimal.ZERO) > 0) {
                        refundDataList.add(refundData);
                        log.info("RejectedPaidRefundScheduler: Processed loan approval ID: {} for loan ID: {}", 
                                loanApproval.getId(), loanApproval.getLoanId());
                    }
                } catch (Exception e) {
                    log.error("RejectedPaidRefundScheduler: Error processing loan approval ID: {} for loan ID: {}", 
                            loanApproval.getId(), loanApproval.getLoanId(), e);
                }
                // Mark as processed
                loanApproval.setIsProcessed(true);
                loanApprovalRepository.save(loanApproval);
            }

            // Generate and send Excel report if there are refunds to process
            if (!refundDataList.isEmpty()) {
                generateAndEmailRefundReport(refundDataList, today);
                log.info("RejectedPaidRefundScheduler: Successfully processed {} refunds and sent email report", 
                        refundDataList.size());
            } else {
                log.info("RejectedPaidRefundScheduler: No valid refund data found to report");
            }

        } catch (Exception e) {
            log.error("RejectedPaidRefundScheduler: Error occurred during rejected paid refund processing: ", e);
        }
    }

    private List<LoanApproval> findRejectedApprovalsToProcess(LocalDate today) {
        // Find today's loan approvals that are rejected and unprocessed with "reject" in context
        return loanApprovalRepository.findTodaysRejectedUnprocessedApprovals(today);
    }

    private RefundData processRejectedLoanApproval(LoanApproval loanApproval) {
        try {
            // Fetch loan by loanId
            Optional<Loans> optionalLoan = loansRepository.findById(loanApproval.getLoanId());
            if (optionalLoan.isEmpty()) {
                log.warn("RejectedPaidRefundScheduler: Loan not found for ID: {}", loanApproval.getLoanId());
                return null;
            }

            Loans loan = optionalLoan.get();

            // Fetch all repayment schedules for the loan with PAID status and eligible remarks
            List<RepaymentSchedule> paidSchedules = repaymentScheduleRepository.findByLoanIdAndStatus(
                    loan.getId(), "PAID");

            // Filter schedules that don't have "PAID_BY_CASH" in remarks and exclude token payments
            List<RepaymentSchedule> eligibleSchedules = paidSchedules.stream()
                    .filter(schedule -> schedule.getRemarks() == null || 
                                      !schedule.getRemarks().contains("PAID_BY_CASH"))
                    .filter(schedule -> schedule.getIsTokenPayment() == null)
                    .toList();

            if (eligibleSchedules.isEmpty()) {
                log.info("RejectedPaidRefundScheduler: No eligible paid schedules found for loan ID: {}", loan.getId());
                return null;
            }

            // Calculate total amount paid
            BigDecimal totalAmountPaid = eligibleSchedules.stream()
                    .map(RepaymentSchedule::getRepaymentAmountPaid)
                    .filter(Objects::nonNull)
                    .reduce(BigDecimal.ZERO, BigDecimal::add);

            log.info("RejectedPaidRefundScheduler: Loan ID: {}, Total Amount Paid: {}, Eligible Schedules: {}", 
                    loan.getId(), totalAmountPaid, eligibleSchedules.size());

            return new RefundData(loan.getId(), totalAmountPaid, loan.getBorrowerUpi());

        } catch (Exception e) {
            log.error("RejectedPaidRefundScheduler: Error processing loan ID: {}", loanApproval.getLoanId(), e);
            return null;
        }
    }

    private void generateAndEmailRefundReport(List<RefundData> refundDataList, LocalDate reportDate) {
        try {
            // Create Excel workbook
            Workbook workbook = new XSSFWorkbook();
            Sheet sheet = workbook.createSheet("refundSheet");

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
            for (RefundData refundData : refundDataList) {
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
            String emailSubject = String.format("Rejected Paid Refund Report - %s", 
                    reportDate.format(DateTimeFormatter.ofPattern("dd-MM-yyyy")));
            String emailBody = String.format(
                "Dear Team,\n\n" +
                "Please find attached the rejected paid refund report for %s.\n\n" +
                "This report contains %d rejected loan approvals with their corresponding paid amounts that need to be refunded.\n\n" +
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
            String fileName = String.format("rejected_refund_report_%s.xlsx", 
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

            log.info("RejectedPaidRefundScheduler: Successfully generated and emailed refund report for {} refunds", 
                    refundDataList.size());

        } catch (IOException e) {
            log.error("RejectedPaidRefundScheduler: Error generating Excel report: ", e);
        } catch (Exception e) {
            log.error("RejectedPaidRefundScheduler: Error sending email report: ", e);
        }
    }

    // Inner class to hold refund data
    private static class RefundData {
        private final Long loanId;
        private final BigDecimal amount;
        private final String upi;

        public RefundData(Long loanId, BigDecimal amount, String upi) {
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