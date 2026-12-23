package com.e_commerce.rest.repositories;


import com.e_commerce.rest.TestContainerConfig;
import com.e_commerce.rest.entity.User;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.data.jpa.test.autoconfigure.DataJpaTest;
import org.springframework.context.annotation.Import;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

@Import(TestContainerConfig.class)
@DataJpaTest
public class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void findUserByUsername_shouldAssertThatIsPresentIsTrue() {
        User user = new User();
        user.setUsername("obada_test");
        user.setPassword("password_test");
        userRepository.save(user);

        Optional<User> result = userRepository.findUserByUsername("obada_test");

        assertTrue(result.isPresent());
        assertEquals("obada_test", result.get().getUsername());

    }

    @Test
    void findUserByUsername_shouldReturnEmpty_whenUserDoesntExist() {
       Optional<User> result = userRepository.findUserByUsername("fake_user");

       assertTrue(result.isEmpty());
    }
}
