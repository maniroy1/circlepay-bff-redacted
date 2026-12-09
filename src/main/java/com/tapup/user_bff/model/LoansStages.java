package com.tapup.user_bff.model;

import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "loans_stages")
public class LoansStages extends Base{

    private Long loanId;

    private String stage;

}
