package com.gepardec.mega.hexagon.user.application;

import com.gepardec.mega.hexagon.shared.domain.model.UserId;
import com.gepardec.mega.hexagon.user.domain.model.User;
import com.gepardec.mega.hexagon.user.domain.port.outbound.UserRepository;
import org.instancio.Instancio;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class GetUserServiceTest {

    @Mock
    UserRepository userRepository;

    @InjectMocks
    GetUserService service;

    @Test
    void findById_shouldReturnUser_whenFound() {
        User user = Instancio.create(User.class);
        when(userRepository.findById(user.id())).thenReturn(Optional.of(user));

        assertThat(service.findById(user.id())).hasValue(user);
    }

    @Test
    void findById_shouldReturnEmpty_whenMissing() {
        UserId id = UserId.generate();
        when(userRepository.findById(id)).thenReturn(Optional.empty());

        assertThat(service.findById(id)).isEmpty();
    }
}
