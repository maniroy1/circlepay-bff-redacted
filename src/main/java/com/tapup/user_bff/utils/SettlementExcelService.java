package com.tapup.user_bff.utils;

import com.tapup.user_bff.model.Settlement;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.stereotype.Service;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

@Service
public class SettlementExcelService {

    private static final Logger log = LoggerFactory.getLogger(SettlementExcelService.class);

    private static final String[] HEADERS = {
        "Bank_UTR_No", "Settlement_Date", "Settlement_Amount", "Settlement_Account_No",
        "Settlement_Account_IFSC", "Settlement_Account_Branch", "Customer_Name",
        "Customer_Business_Name", "Customer_Phone", "Collection_By",
        "CirclePay_Transaction_ID", "CirclePay_Transaction_Date", "Autopay_setup_date", "Remarks", "Party_Code"
    };

    private static final DateTimeFormatter DATE_FORMATTER = DateTimeFormatter.ofPattern("yyyy-MM-dd");

    /**
     * Generates an Excel (.xlsx) file for settlements data
     */
    public byte[] generateSettlementsExcel(List<Settlement> settlements, Long lenderId, LocalDate settlementDate) throws IOException {
        log.info("Generating Excel file for {} settlements for lender ID: {} on date: {}", 
                settlements.size(), lenderId, settlementDate);

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Settlement Report");
            
            // Create header row
            createHeaderRow(sheet, workbook);
            
            // Create data rows
            createDataRows(sheet, settlements, workbook);
            
            // Auto-size columns
            autoSizeColumns(sheet);
            
            // Write to byte array
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            
            byte[] excelData = outputStream.toByteArray();
            log.info("Successfully generated Excel file with {} bytes for lender ID: {}", 
                    excelData.length, lenderId);
            
            return excelData;
        }
    }

    private void createHeaderRow(Sheet sheet, Workbook workbook) {
        Row headerRow = sheet.createRow(0);
        
        // Create header style
        CellStyle headerStyle = workbook.createCellStyle();
        Font headerFont = workbook.createFont();
        headerFont.setBold(true);
        headerFont.setFontHeightInPoints((short) 12);
        headerStyle.setFont(headerFont);
        headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
        headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);
        headerStyle.setBorderBottom(BorderStyle.THIN);
        headerStyle.setBorderTop(BorderStyle.THIN);
        headerStyle.setBorderRight(BorderStyle.THIN);
        headerStyle.setBorderLeft(BorderStyle.THIN);
        
        // Create header cells
        for (int i = 0; i < HEADERS.length; i++) {
            Cell cell = headerRow.createCell(i);
            cell.setCellValue(HEADERS[i]);
            cell.setCellStyle(headerStyle);
        }
    }

    private void createDataRows(Sheet sheet, List<Settlement> settlements, Workbook workbook) {
        // Create data style
        CellStyle dataStyle = workbook.createCellStyle();
        dataStyle.setBorderBottom(BorderStyle.THIN);
        dataStyle.setBorderTop(BorderStyle.THIN);
        dataStyle.setBorderRight(BorderStyle.THIN);
        dataStyle.setBorderLeft(BorderStyle.THIN);
        
        // Create date style
        CellStyle dateStyle = workbook.createCellStyle();
        dateStyle.cloneStyleFrom(dataStyle);
        CreationHelper createHelper = workbook.getCreationHelper();
        dateStyle.setDataFormat(createHelper.createDataFormat().getFormat("yyyy-mm-dd"));
        
        // Create number style
        CellStyle numberStyle = workbook.createCellStyle();
        numberStyle.cloneStyleFrom(dataStyle);
        numberStyle.setDataFormat(createHelper.createDataFormat().getFormat("0.00"));
        
        int rowNum = 1;
        for (Settlement settlement : settlements) {
            Row row = sheet.createRow(rowNum++);
            
            // Bank UTR No
            createCell(row, 0, settlement.getBankUtrNo(), dataStyle);
            
            // Settlement Date
            createDateCell(row, 1, settlement.getSettlementDate(), dateStyle);
            
            // Settlement Amount
            createNumberCell(row, 2, settlement.getSettlementAmount(), numberStyle);
            
            // Settlement Account No
            createCell(row, 3, settlement.getSettlementAccountNo(), dataStyle);
            
            // Settlement Account IFSC
            createCell(row, 4, settlement.getSettlementAccountIfsc(), dataStyle);
            
            // Settlement Account Branch
            createCell(row, 5, settlement.getSettlementAccountBranch(), dataStyle);
            
            // Customer Name
            createCell(row, 6, settlement.getCustomerName(), dataStyle);
            
            // Customer Business Name
            createCell(row, 7, settlement.getCustomerBusinessName(), dataStyle);
            
            // Customer Phone
            createCell(row, 8, settlement.getCustomerPhone(), dataStyle);
            
            // Collection By
            createCell(row, 9, settlement.getCollectionBy(), dataStyle);
            
            // CirclePay Transaction ID
            createCell(row, 10, settlement.getCirclePayTransactionId(), dataStyle);
            
            // CirclePay Transaction Date
            createDateCell(row, 11, settlement.getCirclePayTransactionDate(), dateStyle);
            
            // Autopay Setup Date
            createDateCell(row, 12, settlement.getAutopaySetupDate(), dateStyle);
            
            // Remarks
            createCell(row, 13, settlement.getRemarks(), dataStyle);

            // Party Code
            createCell(row, 14, settlement.getPartyCode(), dataStyle);
        }
    }

    private void createCell(Row row, int columnIndex, String value, CellStyle style) {
        Cell cell = row.createCell(columnIndex);
        cell.setCellValue(value != null ? value : "");
        cell.setCellStyle(style);
    }

    private void createDateCell(Row row, int columnIndex, LocalDate date, CellStyle style) {
        Cell cell = row.createCell(columnIndex);
        if (date != null) {
            cell.setCellValue(date.format(DATE_FORMATTER));
        } else {
            cell.setCellValue("");
        }
        cell.setCellStyle(style);
    }

    private void createNumberCell(Row row, int columnIndex, BigDecimal amount, CellStyle style) {
        Cell cell = row.createCell(columnIndex);
        if (amount != null) {
            cell.setCellValue(amount.doubleValue());
        } else {
            cell.setCellValue(0.00);
        }
        cell.setCellStyle(style);
    }

    private void autoSizeColumns(Sheet sheet) {
        for (int i = 0; i < HEADERS.length; i++) {
            sheet.autoSizeColumn(i);
            // Set a maximum width to prevent extremely wide columns
            int currentWidth = sheet.getColumnWidth(i);
            if (currentWidth > 15000) { // 15000 units ≈ 150 characters
                sheet.setColumnWidth(i, 15000);
            }
        }
    }

    public String generateFileName(Long lenderId, LocalDate settlementDate) {
        return String.format("settlement_report_lender_%d_%s.xlsx", 
                lenderId, settlementDate.format(DATE_FORMATTER));
    }
}