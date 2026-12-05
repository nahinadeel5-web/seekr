
package com.seekr.api;

import com.seekr.search.SearchEngine;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(SearchController.class)
@Import(GlobalExceptionHandler.class)
class SearchControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private SearchEngine searchEngine;

    @Test
    void shouldRejectEmptyQuery() throws Exception {

        mockMvc.perform(
                get("/api/search").param("q", "")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value(400))
                .andExpect(jsonPath("$.message")
                        .value("Search query cannot be empty."));
    }

    @Test
    void shouldRejectInvalidPage() throws Exception {

        mockMvc.perform(
                get("/api/search")
                        .param("q", "java")
                        .param("page", "0")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Page number must be at least 1."));
    }

    @Test
    void shouldRejectInvalidPageSize() throws Exception {

        mockMvc.perform(
                get("/api/search")
                        .param("q", "java")
                        .param("size", "100")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Page size must be between 1 and 50."));
    }

    @Test
    void shouldRejectMissingQuery() throws Exception {

        mockMvc.perform(
                get("/api/search")
        )
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.message")
                        .value("Required parameter is missing: q"));
    }
}
