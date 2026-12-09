package com.tapup.user_bff.model;

import jakarta.persistence.*;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "supplier_transaction_upload")
public class SupplierTransactionUpload extends Base {

    @Column(name = "file_url", nullable = false)
    private String fileUrl;

    @Column(name = "upload_user_id", nullable = false)
    private Long uploadUserId;

    @Column(name = "lender_id", nullable = false)
    private Long lenderId;

    @Column(name = "type", nullable = false)
    private String type;
}