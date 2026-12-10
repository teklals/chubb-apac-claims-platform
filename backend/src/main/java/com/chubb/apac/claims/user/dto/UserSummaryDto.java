package com.chubb.apac.claims.user.dto;

import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import lombok.AllArgsConstructor;
import lombok.Builder;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.util.UUID;

@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class UserSummaryDto {
    private UUID id;
    private String email;
    private String fullName;
    private Role role;
    private String marketCode;
    private String phone;

    public static UserSummaryDto from(User user) {
        return UserSummaryDto.builder()
                .id(user.getId())
                .email(user.getEmail())
                .fullName(user.getFullName())
                .role(user.getRole())
                .marketCode(user.getMarketCode())
                .phone(user.getPhone())
                .build();
    }
}
