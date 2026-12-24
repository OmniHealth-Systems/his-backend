package com.clinic.configservice;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;

@SpringBootTest(properties = {
        "spring.profiles.active=native",
        "eureka.client.register-with-eureka=false",
        "eureka.client.fetch-registry=false"
})
class ConfigServiceApplicationTests {

    @Test
    void contextLoads() {
    }

}
