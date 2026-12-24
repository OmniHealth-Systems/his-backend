package com.clinic.Gateway_Service.controller;

import org.junit.jupiter.api.Test;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

class FallbackControllerTest {

    private final MockMvc mvc = MockMvcBuilders.standaloneSetup(new FallbackController()).build();

    @Test
    void returnsServiceUnavailableForKnownFallbackPath() throws Exception {
        mvc.perform(get("/fallback/ms-citas"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.path").value("/fallback/ms-citas"))
                .andExpect(jsonPath("$.message").isString());
    }

    @Test
    void returnsServiceUnavailableForDefaultFallback() throws Exception {
        mvc.perform(get("/fallback"))
                .andExpect(status().isServiceUnavailable())
                .andExpect(jsonPath("$.status").value(503))
                .andExpect(jsonPath("$.path").value("/fallback"));
    }
}
