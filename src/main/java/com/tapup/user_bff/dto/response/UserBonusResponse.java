package com.tapup.user_bff.dto.response;

import com.tapup.user_bff.dto.program.UserBonusDto;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.math.BigDecimal;
import java.util.List;
import java.util.Map;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserBonusResponse {
    
    private List<UserBonusDto> bonuses;
    private Map<String, BigDecimal> statusBonusSum;
    private Long totalElements;
    private Integer totalPages;
    private Integer currentPage;
    private Integer pageSize;
    private Boolean hasNext;
    private Boolean hasPrevious;
}