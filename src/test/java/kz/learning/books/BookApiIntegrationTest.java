package kz.learning.books;

import com.fasterxml.jackson.databind.ObjectMapper;
import jakarta.persistence.EntityManager;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/** Integration tests cover HTTP, services, and a real PostgreSQL database; changes are rolled back. */
@SpringBootTest
@AutoConfigureMockMvc
@ActiveProfiles("test")
@Transactional
class BookApiIntegrationTest {
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired EntityManager entityManager;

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
        // Reload from PostgreSQL to verify persistence after domain/entity mapping.
        entityManager.flush();
        entityManager.clear();
        mvc.perform(get("/api/books/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.title").value("Java 21"))
                .andExpect(jsonPath("$.read").value(true));
        mvc.perform(delete("/api/books/{id}", id)).andExpect(status().isNoContent());
        entityManager.flush();
        entityManager.clear();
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
    void missingBookOperationsReturn404() throws Exception {
        mvc.perform(get("/api/books/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.detail").value("Книга с id=" + Long.MAX_VALUE + " не найдена"));
        mvc.perform(put("/api/books/{id}", Long.MAX_VALUE).contentType("application/json")
                        .content("""
                                {"title":"Java","author":"Student","read":false}
                                """))
                .andExpect(status().isNotFound());
        mvc.perform(delete("/api/books/{id}", Long.MAX_VALUE))
                .andExpect(status().isNotFound());
    }

    @Test
    void servesSwaggerAndOpenApi() throws Exception {
        mvc.perform(get("/swagger-ui/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Учебный каталог книг"))
                .andExpect(jsonPath("$.components.schemas.BookResponse.properties.read").exists())
                .andExpect(jsonPath("$.paths['/api/books'].post").exists());
    }
}
