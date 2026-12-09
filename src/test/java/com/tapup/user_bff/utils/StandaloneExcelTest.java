package com.tapup.user_bff.utils;

import com.tapup.user_bff.model.Settlement;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;

import java.io.ByteArrayOutputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

/**
 * Standalone test to verify Excel generation works with Apache POI
 * This can be run independently to test the Excel functionality
 */
public class StandaloneExcelTest {

    public static void main(String[] args) {
        try {
            testExcelGeneration();
            System.out.println("Excel generation test passed successfully!");
        } catch (Exception e) {
            System.err.println("Excel generation test failed: " + e.getMessage());
            e.printStackTrace();
        }
    }

    private static void testExcelGeneration() throws IOException {
        // Create test data
        Settlement settlement = new Settlement();
        settlement.setBankUtrNo("UTR123456");
        settlement.setSettlementDate(LocalDate.of(2024, 1, 15));
        settlement.setSettlementAmount(new BigDecimal("1000.50"));
        settlement.setSettlementAccountNo("123456789");
        settlement.setSettlementAccountIfsc("HDFC0001234");
        settlement.setSettlementAccountBranch("Mumbai Main");
        settlement.setCustomerName("John Doe");
        settlement.setCustomerBusinessName("Doe Enterprises");
        settlement.setCustomerPhone("9876543210");
        settlement.setCollectionBy("CirclePay");
        settlement.setCirclePayTransactionId("CP123456");
        settlement.setCirclePayTransactionDate(LocalDate.of(2024, 1, 15));
        settlement.setAutopaySetupDate(LocalDate.of(2024, 1, 14));
        settlement.setRemarks("Test settlement");

        List<Settlement> settlements = Arrays.asList(settlement);

        // Generate Excel
        byte[] excelData = generateExcel(settlements);
        
        // Verify data was generated
        if (excelData == null || excelData.length == 0) {
            throw new RuntimeException("Excel data is empty");
        }

        System.out.println("Generated Excel file with " + excelData.length + " bytes");
        
        // Optionally save to file for manual inspection
        try (FileOutputStream fos = new FileOutputStream("/tmp/test_settlement.xlsx")) {
            fos.write(excelData);
            System.out.println("Excel file saved to /tmp/test_settlement.xlsx");
        } catch (Exception e) {
            System.out.println("Could not save to /tmp (this is optional): " + e.getMessage());
        }
    }

    private static byte[] generateExcel(List<Settlement> settlements) throws IOException {
        String[] headers = {
            "Bank_UTR_No", "Settlement_Date", "Settlement_Amount", "Settlement_Account_No",
            "Settlement_Account_IFSC", "Settlement_Account_Branch", "Customer_Name",
            "Customer_Business_Name", "Customer_Phone", "Collection_By",
            "CirclePay_Transaction_ID", "CirclePay_Transaction_Date", "Autopay_setup_date", "Remarks"
        };

        try (Workbook workbook = new XSSFWorkbook()) {
            Sheet sheet = workbook.createSheet("Settlement Report");
            
            // Create header row
            Row headerRow = sheet.createRow(0);
            CellStyle headerStyle = workbook.createCellStyle();
            Font headerFont = workbook.createFont();
            headerFont.setBold(true);
            headerStyle.setFont(headerFont);
            headerStyle.setFillForegroundColor(IndexedColors.LIGHT_BLUE.getIndex());
            headerStyle.setFillPattern(FillPatternType.SOLID_FOREGROUND);

            for (int i = 0; i < headers.length; i++) {
                Cell cell = headerRow.createCell(i);
                cell.setCellValue(headers[i]);
                cell.setCellStyle(headerStyle);
            }

            // Create data rows
            int rowNum = 1;
            for (Settlement settlement : settlements) {
                Row row = sheet.createRow(rowNum++);
                
                row.createCell(0).setCellValue(settlement.getBankUtrNo() != null ? settlement.getBankUtrNo() : "");
                row.createCell(1).setCellValue(settlement.getSettlementDate() != null ? settlement.getSettlementDate().toString() : "");
                row.createCell(2).setCellValue(settlement.getSettlementAmount() != null ? settlement.getSettlementAmount().doubleValue() : 0.0);
                row.createCell(3).setCellValue(settlement.getSettlementAccountNo() != null ? settlement.getSettlementAccountNo() : "");
                row.createCell(4).setCellValue(settlement.getSettlementAccountIfsc() != null ? settlement.getSettlementAccountIfsc() : "");
                row.createCell(5).setCellValue(settlement.getSettlementAccountBranch() != null ? settlement.getSettlementAccountBranch() : "");
                row.createCell(6).setCellValue(settlement.getCustomerName() != null ? settlement.getCustomerName() : "");
                row.createCell(7).setCellValue(settlement.getCustomerBusinessName() != null ? settlement.getCustomerBusinessName() : "");
                row.createCell(8).setCellValue(settlement.getCustomerPhone() != null ? settlement.getCustomerPhone() : "");
                row.createCell(9).setCellValue(settlement.getCollectionBy() != null ? settlement.getCollectionBy() : "");
                row.createCell(10).setCellValue(settlement.getCirclePayTransactionId() != null ? settlement.getCirclePayTransactionId() : "");
                row.createCell(11).setCellValue(settlement.getCirclePayTransactionDate() != null ? settlement.getCirclePayTransactionDate().toString() : "");
                row.createCell(12).setCellValue(settlement.getAutopaySetupDate() != null ? settlement.getAutopaySetupDate().toString() : "");
                row.createCell(13).setCellValue(settlement.getRemarks() != null ? settlement.getRemarks() : "");
            }

            // Auto-size columns
            for (int i = 0; i < headers.length; i++) {
                sheet.autoSizeColumn(i);
            }

            // Write to byte array
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            workbook.write(outputStream);
            return outputStream.toByteArray();
        }
    }
}