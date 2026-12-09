package com.tapup.user_bff.dto.request.society;


import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class CreateSocietyFlatsRequest {

    private Long societyId;
    private Long adminId;
}
