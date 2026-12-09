package com.tapup.user_bff.service;

import com.itextpdf.text.DocumentException;
import com.tapup.user_bff.app_enum.RepaymentStatus;
import com.tapup.user_bff.configuration.ApplicationException;
import com.tapup.user_bff.configuration.Paginate;
import com.tapup.user_bff.configuration.PaginateResponse;
import com.tapup.user_bff.dto.request.admin.CreateAccountRequest;
import com.tapup.user_bff.dto.request.society.CreateSocietyFlatsRequest;
import com.tapup.user_bff.dto.request.society.CreateSocietyRequest;
import com.tapup.user_bff.dto.response.admin.SocietyFlatsAdminResponse;
import com.tapup.user_bff.dto.response.admin.SocietyFlatsPaymentsResponse;
import com.tapup.user_bff.dto.society.SocietyDetailsDto;
import com.tapup.user_bff.dto.society.SocietyFlatsDto;
import com.tapup.user_bff.model.*;
import com.tapup.user_bff.repository.SocietyDetailsRepository;
import com.tapup.user_bff.repository.SocietyFlatsRepository;
import com.tapup.user_bff.repository.UserAccountRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.security.dto.RegistrationRequest;
import com.tapup.user_bff.security.security_enum.UserRole;
import lombok.extern.slf4j.Slf4j;
import org.apache.commons.lang3.StringUtils;
import org.apache.poi.ss.usermodel.*;
import org.apache.poi.xssf.usermodel.XSSFWorkbook;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.stereotype.Service;
import org.springframework.util.CollectionUtils;
import org.springframework.web.multipart.MultipartFile;
import org.thymeleaf.TemplateEngine;
import org.thymeleaf.context.Context;
import org.xhtmlrenderer.pdf.ITextRenderer;

import java.io.*;
import java.math.BigDecimal;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.stream.Collectors;

@Slf4j
@Service
public class SocietyService {

    private final SocietyDetailsRepository societyDetailsRepository;
    private final SocietyFlatsRepository societyFlatsRepository;
    private final BCryptPasswordEncoder bCryptPasswordEncoder;
    private final UserAccountRepository userAccountRepository;
    private final SocietyFlatsService societyFlatsService;
    private final LoanService loanService;
    private final RepaymentScheduleService repaymentScheduleService;
    private final UserRepository userRepository;
    private final TemplateEngine templateEngine;


    @Autowired
    public SocietyService(SocietyDetailsRepository societyDetailsRepository, SocietyFlatsRepository societyFlatsRepository,
                          BCryptPasswordEncoder bCryptPasswordEncoder, UserAccountRepository userAccountRepository,
                          SocietyFlatsService societyFlatsService, LoanService loanService,
                          RepaymentScheduleService repaymentScheduleService, UserRepository userRepository, TemplateEngine templateEngine) {
        this.societyDetailsRepository = societyDetailsRepository;
        this.societyFlatsRepository = societyFlatsRepository;
        this.bCryptPasswordEncoder = bCryptPasswordEncoder;
        this.userAccountRepository = userAccountRepository;
        this.societyFlatsService = societyFlatsService;
        this.loanService = loanService;
        this.repaymentScheduleService = repaymentScheduleService;
        this.userRepository = userRepository;
        this.templateEngine = templateEngine;
    }

    public SocietyFlats updateSocietyFlatTenant(Long societyFlatId, Long tenantId, Long loanId, String tenantName) {
        Optional<SocietyFlats> societyFlatsOptional = societyFlatsRepository.findById(societyFlatId);
        SocietyFlats societyFlats;
        if(societyFlatsOptional.isPresent()) {
            societyFlats = societyFlatsOptional.get();
            societyFlats.setTenantId(tenantId);
            societyFlats.setPaymentSetupId(loanId);
            societyFlats.setTenantName(tenantName);
            return  societyFlatsRepository.save(societyFlats);
        }
        return null;
    }

    public SocietyFlats removeSocietyFlatTenant(Long societyFlatId) {
        Optional<SocietyFlats> societyFlatsOptional = societyFlatsRepository.findById(societyFlatId);
        SocietyFlats societyFlats;
        if(societyFlatsOptional.isPresent()) {
            societyFlats = societyFlatsOptional.get();
            societyFlats.setTenantId(null);
            societyFlats.setTenantName(null);
            societyFlats.setPaymentSetupId(null);
            return  societyFlatsRepository.save(societyFlats);
        }
        return null;
    }

    public SocietyDetails createSocietyDetails(CreateSocietyRequest request) {

        SocietyDetails societyDetails = null;

        if(request.getId() != null)
            societyDetails = societyDetailsRepository.findById(request.getId()).get();
        else
            societyDetails = new SocietyDetails();

        societyDetails.setSocietyName(request.getSocietyName());
        societyDetails.setAddress(request.getAddress());
        societyDetails.setAdminId(request.getAdminId());
        societyDetails.setTotalFlats(request.getTotalFlats());

        societyDetails.setTotalBudget(request.getTotalBudget());
        societyDetails.setUsedBudget(BigDecimal.ZERO);

        societyDetails.setMinReward(request.getMinReward());
        societyDetails.setMaxReward(request.getMaxReward());
        societyDetails.setOnboardedUsers(0);

        return societyDetailsRepository.save(societyDetails);
    }

    public List<SocietyFlats> createSocietyFlats(CreateSocietyFlatsRequest request) {

        SocietyDetails societyDetails = null;

        if(request.getAdminId() != null)
            societyDetails = societyDetailsRepository.findByAdminId(request.getAdminId()).get();
        else
            societyDetails = new SocietyDetails();

        List<SocietyFlats> societyFlats = new ArrayList<>();

        SocietyFlats s1 = SocietyFlats.builder()
                .societyId(request.getSocietyId())
                .adminId(request.getAdminId())
                .block("A")
                .flatNumber("101")
                .maintenanceFees(1000)
                .build();

        societyFlats.add(s1);

        SocietyFlats s2 = SocietyFlats.builder()
                .societyId(request.getSocietyId())
                .adminId(request.getAdminId())
                .block("A")
                .flatNumber("102")
                .maintenanceFees(1000)
                .build();

        societyFlats.add(s2);

        SocietyFlats s3 = SocietyFlats.builder()
                .societyId(request.getSocietyId())
                .adminId(request.getAdminId())
                .block("B")
                .flatNumber("201")
                .maintenanceFees(2000)
                .build();

        societyFlats.add(s3);

        SocietyFlats s4 = SocietyFlats.builder()
                .societyId(request.getSocietyId())
                .adminId(request.getAdminId())
                .block("B")
                .flatNumber("202")
                .maintenanceFees(2000)
                .build();

        societyFlats.add(s4);



        return (List<SocietyFlats>) societyFlatsRepository.saveAll(societyFlats);
    }

    public List<SocietyFlatsDto> getSocietyFlatsDto(Long adminId) {

        List<SocietyFlats> societyFlats = societyFlatsRepository.findByAdminId(adminId);
        List<SocietyFlatsDto> societyFlatsDtos = new ArrayList<>();

        for(SocietyFlats flats : societyFlats) {
            SocietyFlatsDto dto = SocietyFlatsDto.builder()
                    .societyFlatId(flats.getId())
                    .block(flats.getBlock())
                    .flatNumber(flats.getFlatNumber())
                    .tenantName(flats.getTenantName())
                    .maintenanceFees(flats.getMaintenanceFees())
                    .tenantId(flats.getTenantId())
                    .build();
            societyFlatsDtos.add(dto);
        }
        return societyFlatsDtos;
    }


    public SocietyDetailsDto getSocietyDetailsByAdminId(Long adminId) {
        SocietyDetails societyDetails = societyDetailsRepository.findByAdminId(adminId).orElse(null);
        if(societyDetails != null) {
            SocietyDetailsDto societyDetailsDto = SocietyDetailsDto.builder()
                    .societyName(societyDetails.getSocietyName())
                    .totalFlats(societyDetails.getTotalFlats())
                    .address(societyDetails.getAddress())
                    .build();
            return societyDetailsDto;
        }
        return null;
    }

    public List<List<String>> readExcelFile(MultipartFile file, Long adminId, Long societyId) throws IOException {
        List<List<String>> data = new ArrayList<>();

        int i = 0;
        try (InputStream inputStream = file.getInputStream();
             Workbook workbook = new XSSFWorkbook(inputStream)) {

            Sheet sheet = workbook.getSheetAt(0); // Read first sheet
            Iterator<Row> rowIterator = sheet.iterator();
            rowIterator.next();

            while (rowIterator.hasNext()) {

                Row row = rowIterator.next();
                List<String> rowData = new ArrayList<>();

                SocietyFlats obj = SocietyFlats.builder()
                        .societyId(societyId)
                        .adminId(adminId)
                        .build();

                obj.setBlock(getCellValueAsString(row.getCell(0)));
                obj.setFlatNumber(getCellValueAsString(row.getCell(1)));
                obj.setTenantName(getCellValueAsString(row.getCell(2)));
                obj.setMaintenanceFees(getCellValueAsNumeric(row.getCell(3)));

                log.info("Processing row : {} , block : {} , flat : {} ", i, obj.getBlock(), obj.getFlatNumber());


                societyFlatsRepository.save(obj);

                data.add(rowData);
            }
        }
        return data;
    }

    private String getCellValueAsString(Cell cell) {
        if (cell == null) return "";
        switch (cell.getCellType()) {
            case STRING: return cell.getStringCellValue();
            case NUMERIC:
                if (DateUtil.isCellDateFormatted(cell)) {
                    return cell.getDateCellValue().toString();
                } else {
                    double numValue = cell.getNumericCellValue();
                    if (numValue == (long) numValue) { // Check if it's a whole number
                        return String.valueOf((long) numValue);
                    } else {
                        return String.valueOf(numValue);
                    }
                }
            case BOOLEAN: return String.valueOf(cell.getBooleanCellValue());
            case FORMULA: return cell.getCellFormula();
            default: return "";
        }
    }

    private Integer getCellValueAsNumeric(Cell cell) {
        if (cell == null) return 0;
        return (int) cell.getNumericCellValue();
    }


    public UserAccount createAccount(CreateAccountRequest request) throws ApplicationException {

        if(StringUtils.isEmpty(request.getEmail()))
            throw new ApplicationException("User Email cannot be empty", HttpStatus.BAD_REQUEST);

        if(StringUtils.isEmpty(request.getUsername()))
            throw new ApplicationException("UserName cannot be empty", HttpStatus.BAD_REQUEST);

        if(StringUtils.isEmpty(request.getPassword()))
            throw new ApplicationException("Password cannot be empty", HttpStatus.BAD_REQUEST);

        UserAccount userAccount = UserAccount.builder()
                .email(request.getEmail())
                .userName(request.getUsername())
                .userType(request.getUserType())
                .userId(request.getUserId())
                .build();

        userAccount.setPassword(bCryptPasswordEncoder.encode(request.getPassword()));

        if(request.getUserType().equalsIgnoreCase("admin"))
            userAccount.setUserType(UserRole.ADMIN.name());
        else
            userAccount.setUserType(UserRole.USER.name());

        userAccount.setCreatedAt(new Date());
        userAccount.setUpdatedAt(new Date());

        userAccountRepository.save(userAccount);

        log.info("{} Account created successfully!", request.getUsername());

        return userAccount;
    }

    public PaginateResponse<SocietyFlatsAdminResponse> getSocietyFlatsDetails(Map<String, Object> params, int pageNo, int pageSize) throws ApplicationException {

        if(pageSize == 0)
            throw new ApplicationException("page size cannot be 0", HttpStatus.BAD_REQUEST);


        List<SocietyFlatsAdminResponse> societyFlatsAdminResponses = new ArrayList<>();
        Page<SocietyFlats> societyFlats = societyFlatsService.findSocietyFlatsByDynamicFilter(
                params,
                PageRequest.of(pageNo, pageSize, Sort.by("createdAt").descending()));


        for(SocietyFlats obj : societyFlats.getContent()) {
            SocietyFlatsAdminResponse societyFlatsAdminResponse = SocietyFlatsAdminResponse.builder()
                    .societyFlatId(obj.getId())
                    .flatNumber(obj.getFlatNumber())
                    .block(obj.getBlock())
                    .maintenanceFees(obj.getMaintenanceFees())
                    .residentName(obj.getTenantName())
                    .autoPayStatus(obj.getTenantId() != null ? "Active" : "Not Registered")
                    .paymentSetupId(obj.getPaymentSetupId())
                    .build();

            if(obj.getTenantId() != null) {
                User tenant = userRepository.findById(obj.getTenantId()).get();
                societyFlatsAdminResponse.setPhoneNumber(tenant.getPhoneNumber());
            }

            if(obj.getPaymentSetupId() != null) {
                Loans loan = loanService.getLoansById(obj.getPaymentSetupId()).get();
                societyFlatsAdminResponse.setPaymentStartDate(loan.getStartDate());

                Optional<RepaymentSchedule> optionalRepaymentSchedule = repaymentScheduleService.findLatestPaidRepaymentSchedule(loan.getId(), "PAID");
                optionalRepaymentSchedule.ifPresent(repaymentSchedule -> societyFlatsAdminResponse.setLastPaymentDate(repaymentSchedule.getUpdatedDateExpected()));


            }

            societyFlatsAdminResponses.add(societyFlatsAdminResponse);
        }

        Paginate metadata = Paginate.builder()
                .page(societyFlats.getTotalPages())
                .size(societyFlats.getSize())
                .totalElements((int) societyFlats.getTotalElements())
                .totalPages(societyFlats.getTotalPages())
                .build();

        return PaginateResponse.<SocietyFlatsAdminResponse>builder()
                .metadata(metadata)
                .data(societyFlatsAdminResponses)
                .build();

    }


    public PaginateResponse<SocietyFlatsPaymentsResponse> getSocietyFlatsPaymentDetails(Map<String, Object> params, int pageNo, int pageSize) throws ApplicationException {

        if (pageSize == 0)
            throw new ApplicationException("page size cannot be 0", HttpStatus.BAD_REQUEST);

        List<SocietyFlatsPaymentsResponse> societyFlatsPaymentsResponses = new ArrayList<>();

        Page<RepaymentSchedule> repaymentSchedulePage = Page.empty();

        Map<String, Object> flatsParam = new HashMap<>();

        if(params.containsKey("flatNumber.like")) {
            flatsParam.put("flatNumber.like", params.get("flatNumber.like"));
            params.remove("flatNumber.like");
        }

        if(params.containsKey("residentName.like")) {
            flatsParam.put("tenantName.like", params.get("residentName.like"));
            params.remove("residentName.like");
        }



        Page<SocietyFlats> societyFlatsPage = societyFlatsService.findSocietyFlatsByDynamicFilter(
                flatsParam,
                PageRequest.of(0, Integer.MAX_VALUE , Sort.by("createdAt").descending()));

        if(!CollectionUtils.isEmpty(societyFlatsPage.getContent())) {
            List<SocietyFlats> societyFlats = societyFlatsPage.getContent();

            Map<Long, SocietyFlats> societyFlatsMap = societyFlats.stream()
                    .collect(Collectors.toMap(
                            SocietyFlats::getId,     // Key: primaryId
                            Function.identity()             // Value: SocietyFlats object
                    ));

            List<Long> societyFlatIds = societyFlats.stream()
                    .map(SocietyFlats::getId)  // Extract societyId
                    .filter(Objects::nonNull)         // Filter out null values (optional)
                    .distinct()                       // Remove duplicates (optional)
                    .collect(Collectors.toList());


            String societyIdsStr = societyFlatIds.stream()
                    .map(String::valueOf)               // Convert Long to String
                    .collect(Collectors.joining(","));

//            String status = "INITIATED,PAID,FAILED,CANCELLED,PAUSED";
//
            params.put("societyFlatId.in", societyIdsStr);
//            params.put("status.in", status);


            repaymentSchedulePage = repaymentScheduleService.findRepaymentSchedulesByDynamicFilter(
                    params,
                    PageRequest.of(pageNo, pageSize , Sort.by("createdAt").descending()));


            for(RepaymentSchedule repaymentSchedule : repaymentSchedulePage.getContent()) {

                SocietyFlatsPaymentsResponse societyFlatsPaymentsResponse = SocietyFlatsPaymentsResponse.builder()
                        .societyFlatId(repaymentSchedule.getSocietyFlatId())
                        .flatNumber(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getFlatNumber())
                        .block(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getBlock())
                        .maintenanceFees(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getMaintenanceFees())
                        .residentName(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getTenantName())
                        .paymentId(repaymentSchedule.getId())
                        .paymentDate(repaymentSchedule.getUpdatedDateExpected())
                        .settlementReference(repaymentSchedule.getSettlementReference())
                        .build();

                if(repaymentSchedule.getStatus().equals(RepaymentStatus.INITIATED.name()))
                    societyFlatsPaymentsResponse.setPaymentStatus("AutoPay Scheduled");
                else if(repaymentSchedule.getStatus().equals(RepaymentStatus.FAILED.name()))
                    societyFlatsPaymentsResponse.setPaymentStatus("Payment Failed");
                else if(repaymentSchedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                    if(StringUtils.isNotEmpty(repaymentSchedule.getSettlementReference()))
                        societyFlatsPaymentsResponse.setPaymentStatus("Settled");
                    else
                        societyFlatsPaymentsResponse.setPaymentStatus("Payment Collected");
                }

                societyFlatsPaymentsResponses.add(societyFlatsPaymentsResponse);
            }
        }
        Paginate metadata = Paginate.builder()
                .page(repaymentSchedulePage.getTotalPages())
                .size(repaymentSchedulePage.getSize())
                .totalElements((int) repaymentSchedulePage.getTotalElements())
                .totalPages(repaymentSchedulePage.getTotalPages())
                .build();

        return PaginateResponse.<SocietyFlatsPaymentsResponse>builder()
                .metadata(metadata)
                .data(societyFlatsPaymentsResponses)
                .build();
    }

    public List<String> findListOfBlocksByAdminId(Long adminId) throws ApplicationException {
        if(adminId == null)
            throw new ApplicationException("Admin Id cannot be null", HttpStatus.BAD_REQUEST);

        return societyFlatsRepository.findDistinctBlocksByAdminId(adminId);
    }

    public byte[] generateInvoicePdf(Long paymentScheduleId) throws DocumentException {

        RepaymentSchedule repaymentSchedule = repaymentScheduleService.findById(paymentScheduleId).get();
        Loans loan = loanService.getLoansById(repaymentSchedule.getLoanId()).get();
        User lender = userRepository.findById(loan.getLenderId()).get();
        User borrower = userRepository.findById(loan.getBorrowerId()).get();
        String borrowerName = borrower.getFirstName();

        if(StringUtils.isNotEmpty(borrower.getLastName()))
            borrowerName = borrowerName + " " + borrower.getLastName();

        SocietyFlats societyFlat = societyFlatsRepository.findById(loan.getSocietyFlatId()).get();

        String flatNumber = "";
        if(StringUtils.isNotEmpty(societyFlat.getBlock()))
            flatNumber = societyFlat.getBlock() + "-";
        if(StringUtils.isNotEmpty(societyFlat.getFlatNumber()))
            flatNumber = flatNumber + societyFlat.getFlatNumber();


        LocalDate today = LocalDate.now();
        DateTimeFormatter formatter = DateTimeFormatter.ofPattern("dd MMMM yyyy", Locale.ENGLISH);
        String todayDate = today.format(formatter);

        String paymentDate = repaymentSchedule.getRepaymentDatePaid().format(formatter);

        String maskedAccount = "";
        if(StringUtils.isNotEmpty(lender.getBeneficiaryAccountNumber()))
            maskedAccount = maskAccount(lender.getBeneficiaryAccountNumber());

        Map<String, Object> data = new HashMap<>();
        data.put("receiptNumber", "ABC-1001-5555");   // to be generated for paid schedules
      //  data.put("dateOfIssue", paymentDate);
        data.put("residentName", borrowerName);
        data.put("flatNumber", flatNumber);
        data.put("phoneNumber", borrower.getPhoneNumber());
        data.put("societyName", lender.getBusinessName());
        data.put("amountPaid", repaymentSchedule.getRepaymentAmountPaid().intValue());
        data.put("paymentMode", "UPI");
        data.put("paymentDate", paymentDate);
        data.put("status", "Collected");
        data.put("transferTimeline", "3-4 working days");
        data.put("paymentReferenceId", "TXN"+repaymentSchedule.getId());
        data.put("bankAccountNumber", maskedAccount);
        data.put("ifscCode", lender.getBeneficiaryIfscCode());

        return generatePdfFromHtml("payment-invoice", data);

    }


    public byte[] generatePdfFromHtml(String templateName, Map<String, Object> data) throws DocumentException {
        // Create Thymeleaf context and inject data
        Context context = new Context();
        context.setVariables(data);

        // Process HTML content using Thymeleaf
        String processedHtml = templateEngine.process(templateName, context);

        // Convert HTML to PDF
        try (ByteArrayOutputStream outputStream = new ByteArrayOutputStream()) {
            ITextRenderer renderer = new ITextRenderer();
            renderer.setDocumentFromString(processedHtml);
            renderer.layout();
            renderer.createPDF(outputStream);
            return outputStream.toByteArray();
        } catch (Exception e) {
            throw new RuntimeException("Error while generating PDF", e);
        }
    }

    public static String maskAccount(String accountNumber) {
        int length = accountNumber.length();
        if (length < 4) {
            return "";
        }
        return "X".repeat(length - 4) + accountNumber.substring(length - 4);
    }



    public ByteArrayInputStream downloadFlatsPaymentDetails(Map<String, Object> params) throws ApplicationException, IOException {

        try (Workbook workbook = new XSSFWorkbook();) {
            Sheet sheet = workbook.createSheet("Payment");

            Row headerRow = sheet.createRow(0);

            headerRow.createCell(0).setCellValue("CirclePay Transaction ID");
            headerRow.createCell(1).setCellValue("Tower/Block");
            headerRow.createCell(2).setCellValue("Flat Number");
            headerRow.createCell(3).setCellValue("Resident Name");

            headerRow.createCell(4).setCellValue("Mobile Number");
            headerRow.createCell(5).setCellValue("Paid Amount");
            headerRow.createCell(6).setCellValue("Payment Status");
            headerRow.createCell(7).setCellValue("Payment Attempt Date");
            headerRow.createCell(8).setCellValue("Payment Success Date");
            headerRow.createCell(9).setCellValue("Payment Failure Reason");
            headerRow.createCell(10).setCellValue("Retry Count");
            headerRow.createCell(11).setCellValue("Settlement Status");
            headerRow.createCell(12).setCellValue("Settlement Date");
            headerRow.createCell(13).setCellValue("Settlement Reference ID (UTR)");
            headerRow.createCell(14).setCellValue("Collected By");
            headerRow.createCell(15).setCellValue("Mode of Payment");
            headerRow.createCell(16).setCellValue("Transaction Notes/Remarks");


            List<SocietyFlatsPaymentsResponse> societyFlatsPaymentsResponses = new ArrayList<>();

            Page<RepaymentSchedule> repaymentSchedulePage = Page.empty();

            Map<String, Object> flatsParam = new HashMap<>();

            if (params.containsKey("flatNumber.like")) {
                flatsParam.put("flatNumber.like", params.get("flatNumber.like"));
                params.remove("flatNumber.like");
            }

            if (params.containsKey("residentName.like")) {
                flatsParam.put("tenantName.like", params.get("residentName.like"));
                params.remove("residentName.like");
            }


            Page<SocietyFlats> societyFlatsPage = societyFlatsService.findSocietyFlatsByDynamicFilter(
                    flatsParam,
                    PageRequest.of(0, Integer.MAX_VALUE, Sort.by("createdAt").descending()));

            if (!CollectionUtils.isEmpty(societyFlatsPage.getContent())) {
                List<SocietyFlats> societyFlats = societyFlatsPage.getContent();

                Map<Long, SocietyFlats> societyFlatsMap = societyFlats.stream()
                        .collect(Collectors.toMap(
                                SocietyFlats::getId,     // Key: primaryId
                                Function.identity()             // Value: SocietyFlats object
                        ));

                List<Long> societyFlatIds = societyFlats.stream()
                        .map(SocietyFlats::getId)  // Extract societyId
                        .filter(Objects::nonNull)         // Filter out null values (optional)
                        .distinct()                       // Remove duplicates (optional)
                        .collect(Collectors.toList());


                String societyIdsStr = societyFlatIds.stream()
                        .map(String::valueOf)               // Convert Long to String
                        .collect(Collectors.joining(","));

//            String status = "INITIATED,PAID,FAILED,CANCELLED,PAUSED";
//
                params.put("societyFlatId.in", societyIdsStr);
//            params.put("status.in", status);


                int pageSize = 100;
                int pageNo = 0;
                int rowNum = 1;

                repaymentSchedulePage = repaymentScheduleService.findRepaymentSchedulesByDynamicFilter(
                        params,
                        PageRequest.of(pageNo, pageSize, Sort.by("createdAt").descending()));

                while (!CollectionUtils.isEmpty(repaymentSchedulePage.getContent())) {

                    for (RepaymentSchedule repaymentSchedule : repaymentSchedulePage.getContent()) {

                        Row dataRow = sheet.createRow(rowNum++);

                        String formattedTransactionId = String.format("TRX%08d", repaymentSchedule.getId());
                        String paymentStatus = "";

                        if (repaymentSchedule.getStatus().equals(RepaymentStatus.INITIATED.name()))
                            paymentStatus = "AutoPay Scheduled";
                        else if (repaymentSchedule.getStatus().equals(RepaymentStatus.FAILED.name()))
                            paymentStatus = "Payment Failed";
                        else if (repaymentSchedule.getStatus().equals(RepaymentStatus.PAID.name())) {
                            if (StringUtils.isNotEmpty(repaymentSchedule.getSettlementReference()))
                                paymentStatus = "Settled";
                            else
                                paymentStatus = "Payment Collected";
                        }

                        String settlementStatus = "";
                        if (paymentStatus.equals("Settled"))
                            settlementStatus = "Settled";
                        else if (paymentStatus.equals("Payment Collected"))
                            settlementStatus = "In Process";

                        String settlementDate = "";
                        if (repaymentSchedule.getSettlementDate() != null)
                            settlementDate = repaymentSchedule.getSettlementDate().toString();
                        else if (paymentStatus.equals("Payment Collected"))
                            settlementDate = "Within 3-4 business days of collection";


                        dataRow.createCell(0).setCellValue(formattedTransactionId);
                        dataRow.createCell(1).setCellValue(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getBlock());
                        dataRow.createCell(2).setCellValue(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getFlatNumber());
                        dataRow.createCell(3).setCellValue(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getTenantName());

                        dataRow.createCell(4).setCellValue(societyFlatsMap.get(repaymentSchedule.getSocietyFlatId()).getTenantPrimaryPhone());
                        dataRow.createCell(5).setCellValue(repaymentSchedule.getRepaymentAmountPaid().doubleValue());
                        dataRow.createCell(6).setCellValue(paymentStatus);
                        dataRow.createCell(7).setCellValue(repaymentSchedule.getUpdatedDateExpected().toString());
                        dataRow.createCell(8).setCellValue(repaymentSchedule.getRepaymentDatePaid() != null ? repaymentSchedule.getRepaymentDatePaid().toString() : null);
                        dataRow.createCell(9).setCellValue(repaymentSchedule.getStatus().equals(RepaymentStatus.FAILED.name()) ? repaymentSchedule.getRemarks() : null);
                        dataRow.createCell(10).setCellValue(repaymentSchedule.getRetryCount() > 1 ? repaymentSchedule.getRetryCount() : 0);
                        dataRow.createCell(11).setCellValue(settlementStatus);
                        dataRow.createCell(12).setCellValue(settlementDate);
                        dataRow.createCell(13).setCellValue(StringUtils.isNotEmpty(repaymentSchedule.getSettlementReference()) ? repaymentSchedule.getSettlementReference() : null);
                        dataRow.createCell(14).setCellValue("CirclePay");
                        dataRow.createCell(15).setCellValue("UPI AutoPay");
                        dataRow.createCell(16).setCellValue("");


                    }

                    pageNo++;
                    repaymentSchedulePage = repaymentScheduleService.findRepaymentSchedulesByDynamicFilter(
                            params,
                            PageRequest.of(pageNo, pageSize, Sort.by("createdAt").descending()));
                }
            }

            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            log.info("downloadingReport ..... wring to workbook");
            workbook.write(outputStream);
            return new ByteArrayInputStream(outputStream.toByteArray());

        }catch (Exception e) {
            log.error("Error : ", e);
            throw new ApplicationException("Error in downloading report : ");
        }
    }


    public ByteArrayInputStream downloadSocietyFlatsDetails(Map<String, Object> params) throws ApplicationException {


        try (Workbook workbook = new XSSFWorkbook();) {
            Sheet sheet = workbook.createSheet("Payment");

            Row headerRow = sheet.createRow(0);

            headerRow.createCell(0).setCellValue("Tower/Block");
            headerRow.createCell(1).setCellValue("Flat Number");
            headerRow.createCell(2).setCellValue("Resident Name");
            headerRow.createCell(3).setCellValue("Mobile Number");

            headerRow.createCell(4).setCellValue("UPI Autopay Status");
            headerRow.createCell(5).setCellValue("Autopay Mandate Start Date");
            headerRow.createCell(6).setCellValue("Next Autopay Date");
            headerRow.createCell(7).setCellValue("Last Payment Status");

            headerRow.createCell(8).setCellValue("Last Payment Date");
            headerRow.createCell(9).setCellValue("Last Payment Amount");
            headerRow.createCell(10).setCellValue("Payment Failure Reason");
            headerRow.createCell(11).setCellValue("Remarks/Notes");


            int pageNo = 0;
            int pageSize = 100;
            int rowNum = 1;

            Page<SocietyFlats> societyFlatsPage = societyFlatsService.findSocietyFlatsByDynamicFilter(
                    params,
                    PageRequest.of(pageNo, pageSize, Sort.by("createdAt").descending()));


            while (!CollectionUtils.isEmpty(societyFlatsPage.getContent())) {

                for(SocietyFlats obj : societyFlatsPage.getContent()) {

                    Row dataRow = sheet.createRow(rowNum++);


                    dataRow.createCell(0).setCellValue(obj.getBlock());


                    dataRow.createCell(1).setCellValue(obj.getFlatNumber());
                    dataRow.createCell(2).setCellValue(obj.getTenantName());
                    dataRow.createCell(3).setCellValue(obj.getTenantPrimaryPhone());
                    dataRow.createCell(4).setCellValue(obj.getTenantId() != null ? "Registered" : "Not Registered");


                    if(obj.getPaymentSetupId() != null) {
                        Loans loan = loanService.getLoansById(obj.getPaymentSetupId()).get();

                        dataRow.createCell(5).setCellValue(loan.getStartDate().toString());

                        Optional<RepaymentSchedule> optionalActiveRepaymentSchedule = repaymentScheduleService.findLatestPaidRepaymentSchedule(loan.getId(), "ACTIVE");
                        optionalActiveRepaymentSchedule.ifPresent(repaymentSchedule -> dataRow.createCell(6).setCellValue(repaymentSchedule.getUpdatedDateExpected()));

                        List<String> list = Arrays.asList("PAID", "FAILED", "PAUSED", "EXPIRED");

                        Optional<RepaymentSchedule> optionalNonActiveRepaymentSchedule = repaymentScheduleService.findLatestNonActiveRepaymentSchedule(loan.getId(), list);

                        if(optionalNonActiveRepaymentSchedule.isPresent()) {
                            dataRow.createCell(7).setCellValue(optionalNonActiveRepaymentSchedule.get().getStatus());
                            if(optionalNonActiveRepaymentSchedule.get().getStatus().equals(RepaymentStatus.PAID.name()))
                                dataRow.createCell(8).setCellValue(optionalNonActiveRepaymentSchedule.get().getRepaymentDatePaid());
                            dataRow.createCell(9).setCellValue(optionalNonActiveRepaymentSchedule.get().getRepaymentAmountExpected().doubleValue());

                            if(optionalNonActiveRepaymentSchedule.get().getStatus().equals(RepaymentStatus.FAILED.name()) ||
                                    optionalNonActiveRepaymentSchedule.get().getStatus().equals(RepaymentStatus.PAUSED.name()) ||
                                    optionalNonActiveRepaymentSchedule.get().getStatus().equals(RepaymentStatus.EXPIRED.name()))
                                dataRow.createCell(10).setCellValue(optionalNonActiveRepaymentSchedule.get().getRemarks());

                        }

                        dataRow.createCell(11).setCellValue("");
                    }
                }

                pageNo++;
                societyFlatsPage = societyFlatsService.findSocietyFlatsByDynamicFilter(
                        params,
                        PageRequest.of(pageNo, pageSize, Sort.by("createdAt").descending()));
            }
            ByteArrayOutputStream outputStream = new ByteArrayOutputStream();
            log.info("downloadingReport ..... wring to workbook");
            workbook.write(outputStream);
            return new ByteArrayInputStream(outputStream.toByteArray());
        } catch (Exception e) {
            log.error("Error : ", e);
            throw new ApplicationException("Error in downloading report : ");
        }
    }


}
