package com.tapup.user_bff.scheduler;

import com.tapup.user_bff.dto.response.DistributorBreakdownDto;
import com.tapup.user_bff.model.Loans;
import com.tapup.user_bff.model.RepaymentSchedule;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.repository.LoansRepository;
import com.tapup.user_bff.repository.RepaymentScheduleRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.utils.EmailService;
import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.ss.util.CellRangeAddress;
import org.apache.poi.xssf.usermodel.*;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Component;

import java.io.ByteArrayOutputStream;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

@Slf4j
@Component
@RequiredArgsConstructor
@ConditionalOnProperty(name = "scheduler.monthly-borrower-report.enabled", havingValue = "true", matchIfMissing = false)
public class MonthlyBorrowerPaidReportScheduler {

    private final RepaymentScheduleRepository repaymentScheduleRepository;
    private final LoansRepository loansRepository;
    private final UserRepository userRepository;
    private final EmailService emailService;

    /**
     * Runs every 1st of month at 9 AM to send monthly settlement reports to borrowers
     * Cron expression: "0 0 9 1 * ?" means:
     * - Second: 0
     * - Minute: 0
     * - Hour: 9
     * - Day of Month: 1
     * - Month: * (every month)
     * - Day of Week: ? (not specified)
     */
    @Scheduled(cron = "0 0 9 1 * ?")
    //@Scheduled(cron = "0 21 19 * * *", zone = "Asia/Kolkata")
    public void sendMonthlyBorrowerReports() {

        log.info("Starting MonthlyBorrowerPaidReportScheduler execution...");

        try {
            // Calculate previous month date range
            YearMonth previousMonth = YearMonth.now().minusMonths(1);
            LocalDate startDate = previousMonth.atDay(1);
            LocalDate endDate = previousMonth.atEndOfMonth();

//            YearMonth previousMonth = YearMonth.now().minusMonths(3);
//            LocalDate startDate = previousMonth.atDay(1);
//            LocalDate endDate = LocalDate.now();

            log.info("Processing reports for period: {} to {}", startDate, endDate);

            // Fetch repayment schedules using optimized database query
            // This filters at DB level instead of loading all 60,000+ records into memory
            List<RepaymentSchedule> repaymentSchedules =
                repaymentScheduleRepository.findPaidSchedulesForMonthlyReport(startDate, endDate);

            log.info("Found {} repayment schedules for previous month (filtered at DB level)", repaymentSchedules.size());

            if (repaymentSchedules.isEmpty()) {
                log.info("No repayment schedules found for previous month. Skipping email generation.");
                return;
            }

            // Group by loan ID to fetch loan details
            Map<Long, List<RepaymentSchedule>> schedulesByLoanId = repaymentSchedules.stream()
                .collect(Collectors.groupingBy(RepaymentSchedule::getLoanId));

            // Fetch all loans
            List<Loans> loans = new ArrayList<>();
            loansRepository.findAllById(schedulesByLoanId.keySet()).forEach(loans::add);
            Map<Long, Loans> loansMap = loans.stream()
                .collect(Collectors.toMap(Loans::getId, loan -> loan));

            // Group by borrower ID
            Map<Long, List<RepaymentSchedule>> schedulesByBorrowerId = new HashMap<>();
            for (Map.Entry<Long, List<RepaymentSchedule>> entry : schedulesByLoanId.entrySet()) {
                Loans loan = loansMap.get(entry.getKey());
                if (loan != null && loan.getBorrowerId() != null) {
                    schedulesByBorrowerId
                        .computeIfAbsent(loan.getBorrowerId(), k -> new ArrayList<>())
                        .addAll(entry.getValue());
                }
            }

            log.info("Processing reports for {} borrowers", schedulesByBorrowerId.size());

            // Process each borrower
            int successCount = 0;
            int skipCount = 0;
            int errorCount = 0;

            for (Map.Entry<Long, List<RepaymentSchedule>> borrowerEntry : schedulesByBorrowerId.entrySet()) {
                try {
                    Long borrowerId = borrowerEntry.getKey();
                    List<RepaymentSchedule> borrowerSchedules = borrowerEntry.getValue();

//                    if(!borrowerId.equals(4L))
//                        continue;

                    // Fetch borrower
                    Optional<User> borrowerOpt = userRepository.findById(borrowerId);
                    if (borrowerOpt.isEmpty()) {
                        log.warn("Borrower not found for ID: {}. Skipping.", borrowerId);
                        skipCount++;
                        continue;
                    }

                    User borrower = borrowerOpt.get();

                    // Check if borrower has email
                    if (StringUtils.isEmpty(borrower.getEmail())) {
                        log.warn("Borrower {} has no email. Skipping.", borrowerId);
                        skipCount++;
                        continue;
                    }

                    // Calculate total amount
                    BigDecimal totalAmount = borrowerSchedules.stream()
                        .map(RepaymentSchedule::getRepaymentAmountExpected)
                        .filter(Objects::nonNull)
                        .reduce(BigDecimal.ZERO, BigDecimal::add);

                    // Skip if total amount is zero
                    if (totalAmount.compareTo(BigDecimal.ZERO) == 0) {
                        log.warn("Borrower {} has zero total amount. Skipping.", borrowerId);
                        skipCount++;
                        continue;
                    }

                    // Group by lender/distributor
                    Map<String, DistributorData> distributorDataMap = new HashMap<>();

                    for (RepaymentSchedule schedule : borrowerSchedules) {
                        Loans loan = loansMap.get(schedule.getLoanId());
                        if (loan == null) continue;

                        // Get lender owner business name
                        String lenderOwnerBusinessName = getLenderOwnerBusinessName(loan);

                        DistributorData data = distributorDataMap.computeIfAbsent(
                            lenderOwnerBusinessName,
                            k -> new DistributorData()
                        );

                        data.transactionCount++;
                        BigDecimal amount = schedule.getRepaymentAmountExpected();
                        if (amount != null) {
                            data.totalAmount = data.totalAmount.add(amount);
                        }
                    }

                    // Create distributor breakdown list
                    List<DistributorBreakdownDto> distributorBreakdowns = new ArrayList<>();
                    for (Map.Entry<String, DistributorData> entry : distributorDataMap.entrySet()) {
                        distributorBreakdowns.add(DistributorBreakdownDto.builder()
                            .distributorName(entry.getKey())
                            .transactionCount(entry.getValue().transactionCount)
                            .totalAmount(formatAmount(entry.getValue().totalAmount))
                            .build());
                    }

                    // Sort by total amount descending
                    distributorBreakdowns.sort((a, b) -> {
                        BigDecimal amtA = parseFormattedAmount(a.getTotalAmount());
                        BigDecimal amtB = parseFormattedAmount(b.getTotalAmount());
                        return amtB.compareTo(amtA);
                    });

                    // Prepare template model
                    String borrowerBusinessName = StringUtils.isNotEmpty(borrower.getBusinessName())
                        ? borrower.getBusinessName()
                        : (StringUtils.isNotEmpty(borrower.getFirstName()) ? borrower.getFirstName() : "Customer");

                    String monthYear = previousMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy"));

                    Map<String, Object> templateModel = new HashMap<>();
                    templateModel.put("borrowerBusinessName", borrowerBusinessName);
                    templateModel.put("monthYear", monthYear);
                    templateModel.put("totalTransactions", borrowerSchedules.size());
                    templateModel.put("totalAmount", formatAmount(totalAmount));
                    templateModel.put("totalDistributors", distributorDataMap.size());
                    templateModel.put("distributorBreakdowns", distributorBreakdowns);

                    // Generate Excel attachment
                    String excelFileName = "Transaction_Details_" + previousMonth.format(DateTimeFormatter.ofPattern("MMMMyyyy")) + ".xlsx";
                    byte[] excelData = generateMonthlyReportExcel(borrowerSchedules, loansMap, distributorDataMap,
                                                                   previousMonth, totalAmount, borrowerBusinessName);

                    // Send email with Excel attachment
                    String subject = "Monthly Settlement Report - " + monthYear;
                    String[] bccEmails = {"ops@example.com", "admin@example.com"};

                    emailService.sendEmailWithTemplateAndAttachment(
                        //borrower.getEmail().trim(),
                            "developer@example.com",
                            subject,
                            "monthly-settlement-report-template",
                            templateModel,
                            excelFileName,
                            excelData,
                            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet",
                            bccEmails
                    );

                    log.info("Monthly report sent to borrower {} ({}) - {} transactions, {} amount",
                        borrowerId, borrower.getEmail(), borrowerSchedules.size(), formatAmount(totalAmount));
                    successCount++;

                } catch (Exception e) {
                    log.error("Error processing monthly report for borrower {}: {}",
                        borrowerEntry.getKey(), e.getMessage(), e);
                    errorCount++;
                }
            }

            log.info("MonthlyBorrowerPaidReportScheduler completed. Success: {}, Skipped: {}, Errors: {}",
                successCount, skipCount, errorCount);

        } catch (Exception e) {
            log.error("Error in MonthlyBorrowerPaidReportScheduler: {}", e.getMessage(), e);
        }
    }

    /**
     * Get lender owner business name from loan
     * If lender has owner, use owner's business name, otherwise use lender's business name
     */
    private String getLenderOwnerBusinessName(Loans loan) {
        try {
            // Get lender
            Optional<User> lenderOpt = userRepository.findById(loan.getLenderId());
            if (lenderOpt.isEmpty()) {
                return "Distributor";
            }

            User lender = lenderOpt.get();

            // Check if lender has owner
            if (lender.getOwnerId() != null) {
                Optional<User> ownerOpt = userRepository.findById(lender.getOwnerId());
                if (ownerOpt.isPresent()) {
                    User owner = ownerOpt.get();
                    return StringUtils.isNotEmpty(owner.getBusinessName())
                        ? owner.getBusinessName()
                        : (StringUtils.isNotEmpty(owner.getFirstName()) ? owner.getFirstName() : "Distributor");
                }
            }

            // Use lender's own business name
            return StringUtils.isNotEmpty(lender.getBusinessName())
                ? lender.getBusinessName()
                : (StringUtils.isNotEmpty(lender.getFirstName()) ? lender.getFirstName() : "Distributor");

        } catch (Exception e) {
            log.error("Error getting lender owner business name for loan {}: {}", loan.getId(), e.getMessage());
            return "Distributor";
        }
    }

    /**
     * Format amount in L (Lakhs) or K (Thousands) notation
     * Examples: 360000 -> "3.6L", 45000 -> "45K", 1500 -> "1,500"
     */
    private String formatAmount(BigDecimal amount) {
        if (amount == null) {
            return "0";
        }

        double value = amount.doubleValue();

        // Lakhs (>= 100,000)
        if (value >= 100000) {
            double lakhs = value / 100000;
            return String.format("%.1fL", lakhs);
        }

        // Thousands (>= 1,000)
        if (value >= 1000) {
            double thousands = value / 1000;
            return String.format("%.0fK", thousands);
        }

        // Less than 1000, show with commas
        return String.format("%,.0f", value);
    }

    /**
     * Parse formatted amount back to BigDecimal (for sorting)
     */
    private BigDecimal parseFormattedAmount(String formattedAmount) {
        if (formattedAmount == null || formattedAmount.isEmpty()) {
            return BigDecimal.ZERO;
        }

        try {
            String cleaned = formattedAmount.replace(",", "");

            if (cleaned.endsWith("L")) {
                double lakhs = Double.parseDouble(cleaned.substring(0, cleaned.length() - 1));
                return BigDecimal.valueOf(lakhs * 100000);
            }

            if (cleaned.endsWith("K")) {
                double thousands = Double.parseDouble(cleaned.substring(0, cleaned.length() - 1));
                return BigDecimal.valueOf(thousands * 1000);
            }

            return new BigDecimal(cleaned);
        } catch (Exception e) {
            log.error("Error parsing formatted amount: {}", formattedAmount, e);
            return BigDecimal.ZERO;
        }
    }

    /**
     * Generate Excel file with monthly report data
     * Contains 3 sheets: Transaction Details, Distributor Summary, Monthly Summary
     */
    private byte[] generateMonthlyReportExcel(List<RepaymentSchedule> schedules,
                                              Map<Long, Loans> loansMap,
                                              Map<String, DistributorData> distributorDataMap,
                                              YearMonth reportMonth,
                                              BigDecimal totalAmount,
                                              String borrowerBusinessName) throws Exception {

        XSSFWorkbook workbook = new XSSFWorkbook();

        try {
            // Create styles
            CellStyle headerStyle = createHeaderStyle(workbook);
            CellStyle dataStyle = createDataStyle(workbook);
            CellStyle alternateRowStyle = createAlternateRowStyle(workbook);
            CellStyle currencyStyle = createCurrencyStyle(workbook);
            CellStyle totalRowStyle = createTotalRowStyle(workbook);

            // Sheet 1: Transaction Details
            createTransactionDetailsSheet(workbook, schedules, loansMap, headerStyle, dataStyle,
                                        alternateRowStyle, currencyStyle, totalRowStyle);

            // Sheet 2: Distributor Summary
            createDistributorSummarySheet(workbook, distributorDataMap, schedules, loansMap,
                                        headerStyle, dataStyle, alternateRowStyle, currencyStyle, totalRowStyle);

            // Sheet 3: Monthly Summary
            createMonthlySummarySheet(workbook, reportMonth, totalAmount, schedules.size(),
                                    distributorDataMap.size(), borrowerBusinessName,
                                    headerStyle, dataStyle, currencyStyle);

            // Write to byte array
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();

        } finally {
            workbook.close();
        }
    }

    /**
     * Create Sheet 1: Transaction Details
     */
    private void createTransactionDetailsSheet(XSSFWorkbook workbook,
                                              List<RepaymentSchedule> schedules,
                                              Map<Long, Loans> loansMap,
                                              CellStyle headerStyle,
                                              CellStyle dataStyle,
                                              CellStyle alternateRowStyle,
                                              CellStyle currencyStyle,
                                              CellStyle totalRowStyle) {

        XSSFSheet sheet = workbook.createSheet("Transaction Details");

        // Set column widths
        sheet.setColumnWidth(0, 5000);  // Transaction ID
        sheet.setColumnWidth(1, 4000);  // Date
        sheet.setColumnWidth(2, 4000);  // Amount
        sheet.setColumnWidth(3, 6000);  // Distributor Name
        sheet.setColumnWidth(4, 5000);  // Invoice Reference
        sheet.setColumnWidth(5, 4000);  // Distributor GST
        sheet.setColumnWidth(6, 4000);  // Payment Method
        //sheet.setColumnWidth(7, 5000);  // Your UPI ID

        // Create header row
        Row headerRow = sheet.createRow(0);
//        String[] headers = {"Transaction ID", "Transaction Date", "Amount (₹)", "Distributor Name",
//                           "Invoice Reference", "Distributor GST", "Payment Method", "Your UPI ID"};

        String[] headers = {"Transaction ID", "Transaction Date", "Amount (₹)", "Distributor Name",
                "Invoice Reference", "Distributor GST", "Payment Method"};

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // Sort schedules by payment date
        List<RepaymentSchedule> sortedSchedules = new ArrayList<>(schedules);
        sortedSchedules.sort(Comparator.comparing(RepaymentSchedule::getRepaymentDatePaid));

        // Data rows
        int rowNum = 1;
        BigDecimal totalAmountSum = BigDecimal.ZERO;

        for (RepaymentSchedule schedule : sortedSchedules) {
            Loans loan = loansMap.get(schedule.getLoanId());
            if (loan == null) continue;

            Row row = sheet.createRow(rowNum);
            CellStyle rowStyle = (rowNum % 2 == 0) ? alternateRowStyle : dataStyle;

            // Transaction ID
            Cell cell0 = row.createCell(0);
            cell0.setCellValue("TXN" + schedule.getId());
            cell0.setCellStyle(rowStyle);

            // Transaction Date
            Cell cell1 = row.createCell(1);
            if (schedule.getRepaymentDatePaid() != null) {
                cell1.setCellValue(schedule.getRepaymentDatePaid().format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            }
            cell1.setCellStyle(rowStyle);

            // Amount
            Cell cell2 = row.createCell(2);
            if (schedule.getRepaymentAmountExpected() != null) {
                cell2.setCellValue(schedule.getRepaymentAmountExpected().doubleValue());
                totalAmountSum = totalAmountSum.add(schedule.getRepaymentAmountExpected());
            }
            CellStyle amountStyle = workbook.createCellStyle();
            amountStyle.cloneStyleFrom(rowStyle);
            amountStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
            cell2.setCellStyle(amountStyle);

            // Distributor Name
            Cell cell3 = row.createCell(3);
            cell3.setCellValue(getLenderOwnerBusinessName(loan));
            cell3.setCellStyle(rowStyle);

            // Invoice Reference
            Cell cell4 = row.createCell(4);
            if (loan.getLenderRemarks() != null) {
                cell4.setCellValue(loan.getLenderRemarks());
            }
            cell4.setCellStyle(rowStyle);

            // Distributor GST (leave blank)
            Cell cell5 = row.createCell(5);
            cell5.setCellValue("");
            cell5.setCellStyle(rowStyle);

            // Payment Method
            Cell cell6 = row.createCell(6);
            cell6.setCellValue("UPI-CIRCLEPAY");
//            if (schedule.getPartner() != null) {
//                cell6.setCellValue(schedule.getPartner());
//            } else {
//                cell6.setCellValue("UPI");
//            }
            cell6.setCellStyle(rowStyle);

            // Your UPI ID
//            Cell cell7 = row.createCell(7);
//            if (loan.getBorrowerUpi() != null) {
//                cell7.setCellValue(loan.getBorrowerUpi());
//            }
//            cell7.setCellStyle(rowStyle);

            rowNum++;
        }

        // Total row
        Row totalRow = sheet.createRow(rowNum);
        Cell totalLabelCell = totalRow.createCell(0);
        totalLabelCell.setCellValue("TOTAL");
        totalLabelCell.setCellStyle(totalRowStyle);

        Cell totalCell = totalRow.createCell(1);
        totalCell.setCellStyle(totalRowStyle);

        Cell totalAmountCell = totalRow.createCell(2);
        totalAmountCell.setCellValue(totalAmountSum.doubleValue());
        CellStyle totalCurrencyStyle = workbook.createCellStyle();
        totalCurrencyStyle.cloneStyleFrom(totalRowStyle);
        totalCurrencyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
        totalAmountCell.setCellStyle(totalCurrencyStyle);

        // Apply total row style to remaining cells
        for (int i = 3; i < 8; i++) {
            Cell cell = totalRow.createCell(i);
            cell.setCellStyle(totalRowStyle);
        }
    }

    /**
     * Create Sheet 2: Distributor Summary
     */
    private void createDistributorSummarySheet(XSSFWorkbook workbook,
                                              Map<String, DistributorData> distributorDataMap,
                                              List<RepaymentSchedule> schedules,
                                              Map<Long, Loans> loansMap,
                                              CellStyle headerStyle,
                                              CellStyle dataStyle,
                                              CellStyle alternateRowStyle,
                                              CellStyle currencyStyle,
                                              CellStyle totalRowStyle) {

        XSSFSheet sheet = workbook.createSheet("Distributor Summary");

        // Set column widths
        sheet.setColumnWidth(0, 6000);  // Distributor Name
        sheet.setColumnWidth(1, 5000);  // Total Transactions
        sheet.setColumnWidth(2, 4000);  // Total Amount
        sheet.setColumnWidth(3, 4000);  // First Payment Date
        sheet.setColumnWidth(4, 4000);  // Last Payment Date

        // Create header row
        Row headerRow = sheet.createRow(0);
        String[] headers = {"Distributor Name", "Total Transactions", "Total Amount (₹)",
                           "First Payment Date", "Last Payment Date"};

        for (int i = 0; i < headers.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(headers[i]);
            cell.setCellStyle(headerStyle);
        }

        // Calculate distributor data with dates
        Map<String, DistributorSummaryData> summaryMap = new HashMap<>();

        for (RepaymentSchedule schedule : schedules) {
            // Skip token payments
            if (schedule.getIsTokenPayment() != null && schedule.getIsTokenPayment()) {
                continue;
            }

            Loans loan = loansMap.get(schedule.getLoanId());
            if (loan == null) continue;

            String distributorName = getLenderOwnerBusinessName(loan);
            DistributorSummaryData data = summaryMap.computeIfAbsent(distributorName, k -> new DistributorSummaryData());

            data.transactionCount++;
            if (schedule.getRepaymentAmountExpected() != null) {
                data.totalAmount = data.totalAmount.add(schedule.getRepaymentAmountExpected());
            }

            // Track first and last payment dates
            LocalDate paymentDate = schedule.getRepaymentDatePaid();
            if (paymentDate != null) {
                if (data.firstPaymentDate == null || paymentDate.isBefore(data.firstPaymentDate)) {
                    data.firstPaymentDate = paymentDate;
                }
                if (data.lastPaymentDate == null || paymentDate.isAfter(data.lastPaymentDate)) {
                    data.lastPaymentDate = paymentDate;
                }
            }
        }

        // Sort by total amount descending
        List<Map.Entry<String, DistributorSummaryData>> sortedEntries = new ArrayList<>(summaryMap.entrySet());
        sortedEntries.sort((a, b) -> b.getValue().totalAmount.compareTo(a.getValue().totalAmount));

        // Data rows
        int rowNum = 1;
        BigDecimal grandTotal = BigDecimal.ZERO;
        int totalTransactions = 0;

        for (Map.Entry<String, DistributorSummaryData> entry : sortedEntries) {
            Row row = sheet.createRow(rowNum);
            CellStyle rowStyle = (rowNum % 2 == 0) ? alternateRowStyle : dataStyle;

            // Distributor Name
            Cell cell0 = row.createCell(0);
            cell0.setCellValue(entry.getKey());
            cell0.setCellStyle(rowStyle);

            // Total Transactions
            Cell cell1 = row.createCell(1);
            cell1.setCellValue(entry.getValue().transactionCount);
            cell1.setCellStyle(rowStyle);
            totalTransactions += entry.getValue().transactionCount;

            // Total Amount
            Cell cell2 = row.createCell(2);
            cell2.setCellValue(entry.getValue().totalAmount.doubleValue());
            CellStyle amountStyle = workbook.createCellStyle();
            amountStyle.cloneStyleFrom(rowStyle);
            amountStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
            cell2.setCellStyle(amountStyle);
            grandTotal = grandTotal.add(entry.getValue().totalAmount);

            // First Payment Date
            Cell cell3 = row.createCell(3);
            if (entry.getValue().firstPaymentDate != null) {
                cell3.setCellValue(entry.getValue().firstPaymentDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            }
            cell3.setCellStyle(rowStyle);

            // Last Payment Date
            Cell cell4 = row.createCell(4);
            if (entry.getValue().lastPaymentDate != null) {
                cell4.setCellValue(entry.getValue().lastPaymentDate.format(DateTimeFormatter.ofPattern("dd/MM/yyyy")));
            }
            cell4.setCellStyle(rowStyle);

            rowNum++;
        }

        // Total row
        Row totalRow = sheet.createRow(rowNum);
        Cell totalLabelCell = totalRow.createCell(0);
        totalLabelCell.setCellValue("TOTAL");
        totalLabelCell.setCellStyle(totalRowStyle);

        Cell totalTransactionsCell = totalRow.createCell(1);
        totalTransactionsCell.setCellValue(totalTransactions);
        totalTransactionsCell.setCellStyle(totalRowStyle);

        Cell totalAmountCell = totalRow.createCell(2);
        totalAmountCell.setCellValue(grandTotal.doubleValue());
        CellStyle totalCurrencyStyle = workbook.createCellStyle();
        totalCurrencyStyle.cloneStyleFrom(totalRowStyle);
        totalCurrencyStyle.setDataFormat(workbook.createDataFormat().getFormat("#,##0.00"));
        totalAmountCell.setCellStyle(totalCurrencyStyle);

        for (int i = 3; i < 5; i++) {
            Cell cell = totalRow.createCell(i);
            cell.setCellStyle(totalRowStyle);
        }
    }

    /**
     * Create Sheet 3: Monthly Summary
     */
    private void createMonthlySummarySheet(XSSFWorkbook workbook,
                                          YearMonth reportMonth,
                                          BigDecimal totalAmount,
                                          int totalTransactions,
                                          int totalDistributors,
                                          String borrowerBusinessName,
                                          CellStyle headerStyle,
                                          CellStyle dataStyle,
                                          CellStyle currencyStyle) {

        XSSFSheet sheet = workbook.createSheet("Monthly Summary");

        // Set column widths
        sheet.setColumnWidth(0, 6000);
        sheet.setColumnWidth(1, 6000);

        int rowNum = 0;

        // Title
        Row titleRow = sheet.createRow(rowNum++);
        Cell titleCell = titleRow.createCell(0);
        titleCell.setCellValue("Monthly Settlement Report");
        CellStyle titleStyle = workbook.createCellStyle();
        XSSFFont titleFont = workbook.createFont();
        titleFont.setBold(true);
        titleFont.setFontHeightInPoints((short) 16);
        titleStyle.setFont(titleFont);
        titleCell.setCellStyle(titleStyle);

        rowNum++; // Empty row

        // Report Period
        Row periodRow = sheet.createRow(rowNum++);
        Cell periodLabelCell = periodRow.createCell(0);
        periodLabelCell.setCellValue("Report Period:");
        periodLabelCell.setCellStyle(headerStyle);
        Cell periodValueCell = periodRow.createCell(1);
        periodValueCell.setCellValue(reportMonth.format(DateTimeFormatter.ofPattern("MMMM yyyy")));
        periodValueCell.setCellStyle(dataStyle);

        // Borrower Name
        Row borrowerRow = sheet.createRow(rowNum++);
        Cell borrowerLabelCell = borrowerRow.createCell(0);
        borrowerLabelCell.setCellValue("Borrower:");
        borrowerLabelCell.setCellStyle(headerStyle);
        Cell borrowerValueCell = borrowerRow.createCell(1);
        borrowerValueCell.setCellValue(borrowerBusinessName);
        borrowerValueCell.setCellStyle(dataStyle);

        rowNum++; // Empty row

        // Summary Section Header
        Row summaryHeaderRow = sheet.createRow(rowNum++);
        Cell summaryHeaderCell = summaryHeaderRow.createCell(0);
        summaryHeaderCell.setCellValue("Summary");
        CellStyle summaryHeaderStyle = workbook.createCellStyle();
        XSSFFont summaryHeaderFont = workbook.createFont();
        summaryHeaderFont.setBold(true);
        summaryHeaderFont.setFontHeightInPoints((short) 14);
        summaryHeaderStyle.setFont(summaryHeaderFont);
        summaryHeaderCell.setCellStyle(summaryHeaderStyle);

        // Total Transactions
        Row transactionsRow = sheet.createRow(rowNum++);
        Cell transactionsLabelCell = transactionsRow.createCell(0);
        transactionsLabelCell.setCellValue("Total Transactions:");
        transactionsLabelCell.setCellStyle(headerStyle);
        Cell transactionsValueCell = transactionsRow.createCell(1);
        transactionsValueCell.setCellValue(totalTransactions);
        transactionsValueCell.setCellStyle(dataStyle);

        // Total Amount
        Row amountRow = sheet.createRow(rowNum++);
        Cell amountLabelCell = amountRow.createCell(0);
        amountLabelCell.setCellValue("Total Amount Paid:");
        amountLabelCell.setCellStyle(headerStyle);
        Cell amountValueCell = amountRow.createCell(1);
        amountValueCell.setCellValue(totalAmount.doubleValue());
        CellStyle amountCurrencyStyle = workbook.createCellStyle();
        amountCurrencyStyle.cloneStyleFrom(dataStyle);
        amountCurrencyStyle.setDataFormat(workbook.createDataFormat().getFormat("₹#,##0.00"));
        amountValueCell.setCellStyle(amountCurrencyStyle);

        // Total Distributors
        Row distributorsRow = sheet.createRow(rowNum++);
        Cell distributorsLabelCell = distributorsRow.createCell(0);
        distributorsLabelCell.setCellValue("Total Distributors:");
        distributorsLabelCell.setCellStyle(headerStyle);
        Cell distributorsValueCell = distributorsRow.createCell(1);
        distributorsValueCell.setCellValue(totalDistributors);
        distributorsValueCell.setCellStyle(dataStyle);

        rowNum++; // Empty row

        // Report Generated On
        Row generatedRow = sheet.createRow(rowNum++);
        Cell generatedLabelCell = generatedRow.createCell(0);
        generatedLabelCell.setCellValue("Report Generated On:");
        generatedLabelCell.setCellStyle(headerStyle);
        Cell generatedValueCell = generatedRow.createCell(1);
        generatedValueCell.setCellValue(LocalDateTime.now().format(DateTimeFormatter.ofPattern("dd/MM/yyyy HH:mm:ss")));
        generatedValueCell.setCellStyle(dataStyle);
    }

    /**
     * Create header cell style (CirclePay green background)
     */
    private CellStyle createHeaderStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // CirclePay green color (#059669)
        XSSFColor circlePayGreen = new XSSFColor(new byte[]{5, (byte)150, 105}, null);
        style.setFillForegroundColor(circlePayGreen);
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // White text
        XSSFFont font = workbook.createFont();
        font.setColor(IndexedColors.WHITE.getIndex());
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);

        // Borders
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        // Center alignment
        style.setAlignment(HorizontalAlignment.CENTER);
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        return style;
    }

    /**
     * Create data cell style
     */
    private CellStyle createDataStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // Borders
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        // Border colors (light gray)
        style.setTopBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setBottomBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setLeftBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setRightBorderColor(IndexedColors.GREY_25_PERCENT.getIndex());

        // Vertical alignment
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        return style;
    }

    /**
     * Create alternate row style (light gray background)
     */
    private CellStyle createAlternateRowStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // Light gray background
        style.setFillForegroundColor(IndexedColors.GREY_25_PERCENT.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // Borders
        style.setBorderTop(BorderStyle.THIN);
        style.setBorderBottom(BorderStyle.THIN);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        // Vertical alignment
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        return style;
    }

    /**
     * Create currency cell style
     */
    private CellStyle createCurrencyStyle(XSSFWorkbook workbook) {
        CellStyle style = createDataStyle(workbook);
        style.setDataFormat(workbook.createDataFormat().getFormat("₹#,##0.00"));
        return style;
    }

    /**
     * Create total row style (bold with CirclePay green text)
     */
    private CellStyle createTotalRowStyle(XSSFWorkbook workbook) {
        CellStyle style = workbook.createCellStyle();

        // Light green background
        style.setFillForegroundColor(IndexedColors.LIGHT_GREEN.getIndex());
        style.setFillPattern(FillPatternType.SOLID_FOREGROUND);

        // Bold font
        XSSFFont font = workbook.createFont();
        font.setBold(true);
        font.setFontHeightInPoints((short) 11);
        style.setFont(font);

        // Borders
        style.setBorderTop(BorderStyle.MEDIUM);
        style.setBorderBottom(BorderStyle.MEDIUM);
        style.setBorderLeft(BorderStyle.THIN);
        style.setBorderRight(BorderStyle.THIN);

        // Vertical alignment
        style.setVerticalAlignment(VerticalAlignment.CENTER);

        return style;
    }

    /**
     * Helper class for distributor summary data with dates
     */
    private static class DistributorSummaryData {
        int transactionCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
        LocalDate firstPaymentDate = null;
        LocalDate lastPaymentDate = null;
    }

    /**
     * Helper class to accumulate distributor data
     */
    private static class DistributorData {
        int transactionCount = 0;
        BigDecimal totalAmount = BigDecimal.ZERO;
    }
}