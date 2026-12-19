package com.kakum.lodge;

import org.junit.jupiter.api.Test;
import org.skyscreamer.jsonassert.JSONAssert;
import org.skyscreamer.jsonassert.JSONCompareMode;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

/**
 * Fails when docs/openapi.json no longer matches what the code generates.
 * To refresh it: start the app and run  curl -s localhost:8080/v3/api-docs -o docs/openapi.json
 */
@SpringBootTest
@AutoConfigureMockMvc
class OpenApiContractTest {

    private static final Path COMMITTED_SPEC = Path.of("docs", "openapi.json");

    @Autowired
    private MockMvc mockMvc;

    @Value("${server.port}")
    private int serverPort;

    @Test
    void committedSpecMatchesTheRunningApi() throws Exception {
        String committed = Files.readString(COMMITTED_SPEC);

        String generated = mockMvc.perform(get("/v3/api-docs").with(request -> {
                    request.setServerPort(serverPort); // the port the app runs on, as in the curl export
                    return request;
                }))
                .andExpect(status().isOk())
                .andReturn().getResponse().getContentAsString();

        JSONAssert.assertEquals("docs/openapi.json is out of date; re-export it from /v3/api-docs",
                committed, generated, JSONCompareMode.NON_EXTENSIBLE);
    }
}
