package com.tapup.user_bff.utils;

import com.tapup.user_bff.model.Settlement;
import org.apache.poi.ss.usermodel.Row;
import org.apache.poi.ss.usermodel.Sheet;
import org.apache.poi.ss.usermodel.Workbook;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class SettlementExcelServiceTest {

    private SettlementExcelService settlementExcelService;

    @BeforeEach
    void setUp() {
        settlementExcelService = new SettlementExcelService();
    }

    @Test
    void testGenerateSettlementsExcel() throws IOException {
        // Arrange
        LocalDate settlementDate = LocalDate.of(2024, 1, 15);
        Long lenderId = 123L;

        Settlement settlement1 = new Settlement();
        settlement1.setBankUtrNo("UTR123456");
        settlement1.setSettlementDate(settlementDate);
        settlement1.setSettlementAmount(new BigDecimal("1000.50"));
        settlement1.setSettlementAccountNo("123456789");
        settlement1.setSettlementAccountIfsc("HDFC0001234");
        settlement1.setSettlementAccountBranch("Mumbai Main");
        settlement1.setCustomerName("John Doe");
        settlement1.setCustomerBusinessName("Doe Enterprises");
        settlement1.setCustomerPhone("9876543210");
        settlement1.setCollectionBy("CirclePay");
        settlement1.setCirclePayTransactionId("CP123456");
        settlement1.setCirclePayTransactionDate(settlementDate);
        settlement1.setAutopaySetupDate(settlementDate.minusDays(1));
        settlement1.setRemarks("Test settlement");

        Settlement settlement2 = new Settlement();
        settlement2.setBankUtrNo("UTR789012");
        settlement2.setSettlementDate(settlementDate);
        settlement2.setSettlementAmount(new BigDecimal("2500.75"));
        settlement2.setSettlementAccountNo("987654321");
        settlement2.setSettlementAccountIfsc("ICICI0001234");
        settlement2.setSettlementAccountBranch("Delhi Branch");
        settlement2.setCustomerName("Jane Smith");
        settlement2.setCustomerBusinessName("Smith Ltd");
        settlement2.setCustomerPhone("8765432109");
        settlement2.setCollectionBy("CirclePay");
        settlement2.setCirclePayTransactionId("CP789012");
        settlement2.setCirclePayTransactionDate(settlementDate);
        settlement2.setAutopaySetupDate(settlementDate.minusDays(2));
        settlement2.setRemarks("Second test settlement");

        List<Settlement> settlements = Arrays.asList(settlement1, settlement2);

        // Act
        byte[] excelData = settlementExcelService.generateSettlementsExcel(settlements, lenderId, settlementDate);

        // Assert
        assertNotNull(excelData);
        assertTrue(excelData.length > 0);

        // Verify Excel content
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(excelData);
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);
            assertEquals("Settlement Report", sheet.getSheetName());

            // Check header row
            Row headerRow = sheet.getRow(0);
            assertNotNull(headerRow);
            assertEquals("Bank_UTR_No", headerRow.getCell(0).getStringCellValue());
            assertEquals("Settlement_Date", headerRow.getCell(1).getStringCellValue());
            assertEquals("Settlement_Amount", headerRow.getCell(2).getStringCellValue());
            assertEquals("Customer_Name", headerRow.getCell(6).getStringCellValue());
            assertEquals("Remarks", headerRow.getCell(13).getStringCellValue());

            // Check first data row
            Row dataRow1 = sheet.getRow(1);
            assertNotNull(dataRow1);
            assertEquals("UTR123456", dataRow1.getCell(0).getStringCellValue());
            assertEquals("2024-01-15", dataRow1.getCell(1).getStringCellValue());
            assertEquals(1000.50, dataRow1.getCell(2).getNumericCellValue(), 0.01);
            assertEquals("John Doe", dataRow1.getCell(6).getStringCellValue());
            assertEquals("Test settlement", dataRow1.getCell(13).getStringCellValue());

            // Check second data row
            Row dataRow2 = sheet.getRow(2);
            assertNotNull(dataRow2);
            assertEquals("UTR789012", dataRow2.getCell(0).getStringCellValue());
            assertEquals("2024-01-15", dataRow2.getCell(1).getStringCellValue());
            assertEquals(2500.75, dataRow2.getCell(2).getNumericCellValue(), 0.01);
            assertEquals("Jane Smith", dataRow2.getCell(6).getStringCellValue());
            assertEquals("Second test settlement", dataRow2.getCell(13).getStringCellValue());

            // Verify we have exactly 3 rows (1 header + 2 data)
            assertEquals(2, sheet.getLastRowNum());
        }
    }

    @Test
    void testGenerateFileNameWithProperExtension() {
        // Arrange
        Long lenderId = 456L;
        LocalDate settlementDate = LocalDate.of(2024, 2, 20);

        // Act
        String fileName = settlementExcelService.generateFileName(lenderId, settlementDate);

        // Assert
        assertEquals("settlement_report_lender_456_2024-02-20.xlsx", fileName);
        assertTrue(fileName.endsWith(".xlsx"));
    }

    @Test
    void testHandleNullValues() throws IOException {
        // Arrange
        LocalDate settlementDate = LocalDate.of(2024, 1, 15);
        Long lenderId = 789L;

        Settlement settlementWithNulls = new Settlement();
        settlementWithNulls.setBankUtrNo(null); // Null value
        settlementWithNulls.setSettlementDate(settlementDate);
        settlementWithNulls.setSettlementAmount(null); // Null amount
        settlementWithNulls.setCustomerName(null); // Null name
        settlementWithNulls.setRemarks(null); // Null remarks

        List<Settlement> settlements = Arrays.asList(settlementWithNulls);

        // Act
        byte[] excelData = settlementExcelService.generateSettlementsExcel(settlements, lenderId, settlementDate);

        // Assert
        assertNotNull(excelData);
        assertTrue(excelData.length > 0);

        // Verify Excel handles null values properly
        try (ByteArrayInputStream inputStream = new ByteArrayInputStream(excelData);
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0);
            Row dataRow = sheet.getRow(1);
            assertNotNull(dataRow);

            // Check that null values are handled gracefully
            assertEquals("", dataRow.getCell(0).getStringCellValue()); // Null Bank UTR
            assertEquals(0.0, dataRow.getCell(2).getNumericCellValue()); // Null amount becomes 0.0
            assertEquals("", dataRow.getCell(6).getStringCellValue()); // Null customer name
            assertEquals("", dataRow.getCell(13).getStringCellValue()); // Null remarks
        }
    }
}