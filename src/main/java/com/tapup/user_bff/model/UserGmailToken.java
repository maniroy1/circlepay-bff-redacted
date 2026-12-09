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
@Table(name = "user_gmail_token")
public class UserGmailToken extends Base {
    
    @Column(name = "user_id", unique = true)
    private Long userId;
    
    @Column(name = "access_token", columnDefinition = "TEXT")
    private String accessToken;
    
    @Column(name = "refresh_token", columnDefinition = "TEXT")
    private String refreshToken;
    
    @Column(name = "token_type")
    private String tokenType;
    
    @Column(name = "expires_in")
    private Long expiresIn;
    
    @Column(name = "scope")
    private String scope;
    
    @Column(name = "email")
    private String email;
} 