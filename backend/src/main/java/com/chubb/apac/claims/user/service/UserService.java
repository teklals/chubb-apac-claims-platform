package com.chubb.apac.claims.user.service;

import com.chubb.apac.claims.common.ApacMarket;
import com.chubb.apac.claims.common.exception.ResourceNotFoundException;
import com.chubb.apac.claims.user.dto.UserSummaryDto;
import com.chubb.apac.claims.user.entity.Role;
import com.chubb.apac.claims.user.entity.User;
import com.chubb.apac.claims.user.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.UUID;

@Service
@RequiredArgsConstructor
public class UserService {

    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public User getById(UUID id) {
        return userRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("User not found with id: " + id));
    }

    @Transactional(readOnly = true)
    public UserSummaryDto getProfile(UUID id) {
        return UserSummaryDto.from(getById(id));
    }

    @Transactional(readOnly = true)
    public List<UserSummaryDto> listActiveOfficers(String marketCode) {
        List<User> officers;
        if (marketCode != null && !marketCode.isBlank()) {
            ApacMarket market = ApacMarket.fromCode(marketCode);
            officers = userRepository.findByRoleAndMarketCodeAndActiveTrue(Role.CLAIMS_OFFICER, market.getMarketCode());
        } else {
            officers = userRepository.findByRoleAndActiveTrue(Role.CLAIMS_OFFICER);
        }
        return officers.stream().map(UserSummaryDto::from).toList();
    }
}
