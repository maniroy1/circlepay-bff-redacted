package com.tapup.user_bff.dto.society;

import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

@Data
@AllArgsConstructor
@NoArgsConstructor
@Builder
public class SocietyDetailsDto {

    private Integer totalFlats;
    private String societyName;
    private String address;

}
