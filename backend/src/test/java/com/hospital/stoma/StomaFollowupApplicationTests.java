package com.hospital.stoma;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc; import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;

@SpringBootTest @AutoConfigureMockMvc
@ActiveProfiles("h2")
class StomaFollowupApplicationTests {

    @Test
    void contextLoads() {
    }
}