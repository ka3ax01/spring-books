package kz.learning.books;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** HTTP-слой + сервис + настоящий PostgreSQL; изменения тестов откатываются. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;

    @Test
    void crudRoundTrip() throws Exception {
        String created = mvc.perform(post("/api/books").contentType("application/json")
                        .content("""
                                {"title":"Java","author":"Student","read":false}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getContentAsString();
        long id = json.readTree(created).get("id").asLong();

        mvc.perform(get("/api/books/{id}", id))
                .andExpect(status().isOk()).andExpect(jsonPath("$.title").value("Java"));
        mvc.perform(get("/api/books"))
                .andExpect(status().isOk()).andExpect(jsonPath("$[0].id").value(id));
        mvc.perform(put("/api/books/{id}", id).contentType("application/json")
                        .content("""
                                {"title":"Java 21","author":"Student","read":true}
                                """))
                .andExpect(status().isOk()).andExpect(jsonPath("$.read").value(true));
        mvc.perform(delete("/api/books/{id}", id)).andExpect(status().isNoContent());
        mvc.perform(get("/api/books/{id}", id)).andExpect(status().isNotFound());
    }

    @Test
    void rejectsBlankTitleAndMissingReadFlag() throws Exception {
        mvc.perform(post("/api/books").contentType("application/json")
                        .content("""
                                {"title":" ","author":"Student"}
                                """))
                .andExpect(status().isBadRequest()).andExpect(jsonPath("$.errors.length()").value(2));
    }

    @Test
    void rejectsMalformedJsonAndId() throws Exception {
        mvc.perform(post("/api/books").contentType("application/json").content("{"))
                .andExpect(status().isBadRequest());
        mvc.perform(get("/api/books/not-a-number")).andExpect(status().isBadRequest());
    }

    @Test
    void servesSwaggerAndOpenApi() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/books'].post").exists());
    }
}
