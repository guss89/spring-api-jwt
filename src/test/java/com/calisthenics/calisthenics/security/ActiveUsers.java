package com.calisthenics.calisthenics.security;

import com.calisthenics.calisthenics.model.User;
import com.calisthenics.calisthenics.repository.UserRepository;

import java.util.Optional;

import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.Mockito.when;

/** Ayuda de pruebas: hace que {@code JwtAuthenticationFilter} encuentre a cualquier id como usuario activo. */
public final class ActiveUsers {

    private ActiveUsers() {
    }

    public static void stub(UserRepository userRepository) {
        when(userRepository.findById(anyLong())).thenAnswer(inv -> {
            User user = new User();
            user.setId(inv.getArgument(0));
            user.setActive(true);
            return Optional.of(user);
        });
    }
}
