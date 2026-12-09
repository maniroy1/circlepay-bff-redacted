package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Builder
@Data
@Entity
@NoArgsConstructor
@AllArgsConstructor
@Table(name = "user_settings")
public class UserSettings extends Base {

    @Column(name = "user_id", unique = true, nullable = false)
    private Long userId;

    @Column(name = "new_customer_require_approval")
    @Builder.Default
    private Boolean newCustomerRequireApproval = false;

    @Column(name = "always_require_approval")
    @Builder.Default
    private Boolean alwaysRequireApproval = false;

    @Column(name = "auto_approval")
    @Builder.Default
    private Boolean autoApproval = true;

    @Column(name = "first_payment_notification", nullable = false)
    @Builder.Default
    private Boolean firstPaymentNotification = false;

    @OneToOne
    @JoinColumn(name = "user_id", insertable = false, updatable = false)
    private User user;
}