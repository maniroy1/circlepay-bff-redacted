package com.tapup.user_bff.scheduler;

import com.tapup.user_bff.model.Settlement;
import com.tapup.user_bff.model.User;
import com.tapup.user_bff.repository.SettlementRepository;
import com.tapup.user_bff.repository.UserRepository;
import com.tapup.user_bff.service.FirebaseNotificationService;
import com.tapup.user_bff.service.SmsService;
import com.tapup.user_bff.utils.EmailService;
import com.tapup.user_bff.utils.SettlementExcelService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.time.LocalDate;
import java.util.Collections;
import java.util.List;
import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.*;
import static org.mockito.Mockito.*;

@ExtendWith(MockitoExtension.class)
class DailyLenderSettlementSchedulerTest {

    private static final String XLSX_CONTENT_TYPE =
            "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet";

    @Mock
    private SettlementRepository settlementRepository;

    @Mock
    private UserRepository userRepository;

    @Mock
    private SettlementExcelService settlementExcelService;

    @Mock
    private EmailService emailService;

    @Mock
    private SmsService smsService;

    @Mock
    private FirebaseNotificationService firebaseNotificationService;

    private DailyLenderSettlementScheduler scheduler;

    @BeforeEach
    void setUp() {
        scheduler = new DailyLenderSettlementScheduler(settlementRepository, userRepository,
                settlementExcelService, emailService, smsService, firebaseNotificationService);
    }

    @Test
    void sendsReportAndMarksSettlementsAsEmailed() throws Exception {
        // Arrange
        LocalDate previousDay = LocalDate.now().minusDays(1);
        Long lenderId = 1L;

        User lender = new User();
        lender.setId(lenderId);
        lender.setEmail("test@example.com");
        lender.setFirstName("John");
        lender.setLastName("Doe");

        Settlement settlement = new Settlement();
        settlement.setLenderId(lenderId);
        settlement.setSettlementDate(previousDay);
        settlement.setSettlementAmount(BigDecimal.valueOf(100.00));
        settlement.setEmailSent(false);
        List<Settlement> settlements = List.of(settlement);

        byte[] excelData = "test,excel,data".getBytes();
        String fileName = "test_file.xlsx";

        when(settlementRepository.findDistinctLenderIdsWithEmailNotSent()).thenReturn(List.of(lenderId));
        when(userRepository.findById(lenderId)).thenReturn(Optional.of(lender));
        when(settlementRepository.findByLenderIdWithEmailNotSent(lenderId)).thenReturn(settlements);
        when(settlementExcelService.generateSettlementsExcel(eq(settlements), eq(lenderId), any(LocalDate.class)))
                .thenReturn(excelData);
        when(settlementExcelService.generateFileName(eq(lenderId), any(LocalDate.class))).thenReturn(fileName);

        // Act
        scheduler.fetchDistinctLenderIdsForPreviousDay();

        // Assert
        verify(emailService).sendEmailWithTemplateAndAttachment(
                eq("test@example.com"), anyString(), eq("supplier-settlement"),
                anyMap(), eq(fileName), eq(excelData), eq(XLSX_CONTENT_TYPE), any(String[].class));
        verify(settlementRepository).saveAll(settlements);
        assertTrue(settlement.getEmailSent());
        // Lender has no phone number, so no SMS or push notification is sent
        verifyNoInteractions(smsService, firebaseNotificationService);
    }

    @Test
    void doesNothingWhenNoSettlementsArePending() {
        // Arrange
        when(settlementRepository.findDistinctLenderIdsWithEmailNotSent()).thenReturn(Collections.emptyList());

        // Act
        scheduler.fetchDistinctLenderIdsForPreviousDay();

        // Assert
        verify(settlementRepository).findDistinctLenderIdsWithEmailNotSent();
        verifyNoMoreInteractions(settlementRepository);
        verifyNoInteractions(userRepository, settlementExcelService, emailService, smsService,
                firebaseNotificationService);
    }

    @Test
    void skipsLenderWithoutEmail() {
        // Arrange
        Long lenderId = 1L;

        User lender = new User();
        lender.setId(lenderId);
        lender.setEmail(""); // Empty email

        when(settlementRepository.findDistinctLenderIdsWithEmailNotSent()).thenReturn(List.of(lenderId));
        when(userRepository.findById(lenderId)).thenReturn(Optional.of(lender));

        // Act
        scheduler.fetchDistinctLenderIdsForPreviousDay();

        // Assert
        verify(userRepository).findById(lenderId);
        verify(settlementRepository, never()).findByLenderIdWithEmailNotSent(anyLong());
        verify(settlementRepository, never()).saveAll(any());
        verifyNoInteractions(settlementExcelService, emailService, smsService, firebaseNotificationService);
    }
}
