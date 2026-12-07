package com.example.week1chat;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = "spring.ai.openai.api-key=test-not-a-real-key")
class Week1ChatApplicationTests {

    @Test
    void contextLoads() {
    }

}
