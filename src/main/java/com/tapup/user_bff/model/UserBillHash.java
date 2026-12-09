package com.tapup.user_bff.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Table;
import lombok.*;

@EqualsAndHashCode(callSuper = true)
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
@Entity
@Table(name = "user_bill_hash")
public class UserBillHash extends Base {
    
    @Column(name = "user_id")
    private Long userId;
    
    @Column(name = "content_hash", unique = true)
    private String contentHash;
    
    @Column(name = "s3_path")
    private String s3Path;
    
    @Column(name = "parsed_data", columnDefinition = "TEXT")
    private String parsedData;  // Store the parsed bill data as JSON
} 