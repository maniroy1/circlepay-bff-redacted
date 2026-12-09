package com.tapup.user_bff.utils;

import org.springframework.stereotype.Service;

import java.time.LocalDate;

@Service
public class DateUtils {



    public LocalDate nextScheduleDate(String tenor, LocalDate inputDate) {
        return switch (tenor) {
            case "daily" -> inputDate.plusDays(1L);
            case "weekly" -> inputDate.plusWeeks(1L);
            case "monthly" -> inputDate.plusMonths(1L);
            case "quarterly" -> inputDate.plusMonths(3L);
            case "halfYearly" -> inputDate.plusMonths(6L);
            case "yearly" -> inputDate.plusYears(1L);
            default -> null;
        };
    }

}
