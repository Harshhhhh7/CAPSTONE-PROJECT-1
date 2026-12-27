
package com.capstone.api_sentinel.repository;

import com.capstone.api_sentinel.application.entity.Application;
import com.capstone.api_sentinel.application.entity.ApplicationStatus;
import com.capstone.api_sentinel.application.repository.ApplicationRepository;
import com.capstone.api_sentinel.user.entity.User;
import com.capstone.api_sentinel.user.repository.UserRepository;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

@SpringBootTest
@Transactional
class ApplicationRepositoryTest {

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private ApplicationRepository applicationRepository;

    @Test
    void testApplicationCrudOperations() {

        // CREATE OWNER
        User owner = new User(
                "Amit Patel",
                "amit.test@example.com",
                "test-hash"
        );

        owner = userRepository.saveAndFlush(owner);

        // CREATE APPLICATION
        Application application = new Application(
                "ShopEasy",
                "https://api.shopeasy.example",
                owner
        );

        application.setDescription("E-commerce application");

        Application savedApplication =
                applicationRepository.saveAndFlush(application);

        assertNotNull(savedApplication.getId());

        // READ BY ID
        Application foundApplication =
                applicationRepository.findById(
                        savedApplication.getId()
                ).orElseThrow();

        assertEquals("ShopEasy", foundApplication.getName());

        // READ APPLICATIONS BY OWNER
        List<Application> applications =
                applicationRepository.findAllByOwner_Id(
                        owner.getId()
                );

        assertEquals(1, applications.size());

        // UPDATE
        foundApplication.setStatus(ApplicationStatus.PAUSED);

        applicationRepository.saveAndFlush(foundApplication);

        List<Application> pausedApplications =
                applicationRepository.findAllByStatus(
                        ApplicationStatus.PAUSED
                );

        assertEquals(1, pausedApplications.size());

        // DELETE
        applicationRepository.delete(foundApplication);
        applicationRepository.flush();

        assertFalse(
                applicationRepository.existsById(
                        savedApplication.getId()
                )
        );
    }
}
