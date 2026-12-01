package co.edu.unicauca.piedrazul.users.infrastructure.adapter.in.web.dto;

import co.edu.unicauca.piedrazul.users.domain.model.User;

public record UserSummaryResponse(
        Long id,
        String username,
        String fullName,
        String email,
        Boolean enabled
) {

    public static UserSummaryResponse from(User user) {
        return new UserSummaryResponse(
                user.getId(),
                user.getUsername(),
                user.getFullName(),
                user.getEmail(),
                user.isEnabled()
        );
    }
}
