
package com.capstone.api_sentinel.repository;

import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.Optional;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class UserRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Test
    void testUserCrudOperations() {

        // CREATE
        User user = new User(
                "Rahul Sharma",
                "rahul.test@example.com",
                "test-hash-not-a-real-password"
        );

        User savedUser = userRepository.saveAndFlush(user);

        assertNotNull(savedUser.getId());

        // READ
        Optional<User> foundUser =
                userRepository.findByEmailIgnoreCase(
                        "RAHUL.TEST@example.com"
                );

        assertTrue(foundUser.isPresent());
        assertEquals(
                "Rahul Sharma",
                foundUser.get().getFullName()
        );

        // UPDATE
        foundUser.get().setFullName("Rahul Updated");

        userRepository.saveAndFlush(foundUser.get());

        User updatedUser =
                userRepository.findById(savedUser.getId())
                        .orElseThrow();

        assertEquals(
                "Rahul Updated",
                updatedUser.getFullName()
        );

        // DELETE
        userRepository.delete(updatedUser);
        userRepository.flush();

        assertFalse(
                userRepository.existsById(savedUser.getId())
        );
    }
}
