package kz.learning.books;

import com.fasterxml.jackson.databind.ObjectMapper;
import kz.learning.books.application.auth.EdsLogin;
import kz.learning.books.application.auth.EdsVerifier;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.security.oauth2.jwt.JwtDecoder;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.context.bean.override.convention.TestBean;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.transaction.annotation.Transactional;

import java.util.Map;

import static org.junit.jupiter.api.Assertions.*;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "EDS_JWT_SECRET_B64=AAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAAA=",
        "eds.jwt-ttl-seconds=300"
})
@AutoConfigureMockMvc
@ActiveProfiles({"test", "eds"})
@Transactional
class EdsApiIntegrationTest {
    @TestBean(enforceOverride = true, methodName = "testVerifier") EdsVerifier verifier;

    static EdsVerifier testVerifier() {
        return (payload, cms) -> {
            if (cms.length != 1 || cms[0] != 42) throw new EdsLogin.Rejected();
            return "123456789012";
        };
    }
    @Autowired MockMvc mvc;
    @Autowired ObjectMapper json;
    @Autowired JdbcTemplate jdbc;
    @Autowired JwtDecoder decoder;

    @Test
    void firstLoginCreatesAccountAndLaterLoginKeepsItsId() throws Exception {
        String first = login(issue());
        String second = login(issue());
        assertEquals(decoder.decode(first).getSubject(), decoder.decode(second).getSubject());
        assertFalse(decoder.decode(first).getClaims().containsValue("123456789012"));
        assertEquals(1, jdbc.queryForObject("SELECT count(*) FROM eds_user WHERE iin = ?", Integer.class, "123456789012"));

        mvc.perform(get("/api/books")).andExpect(status().isUnauthorized());
        mvc.perform(get("/api/books").header("Authorization", "Bearer invalid"))
                .andExpect(status().isUnauthorized());
        mvc.perform(get("/api/books").header("Authorization", "Bearer " + first)).andExpect(status().isOk());
        mvc.perform(get("/eds-login.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk())
                .andExpect(jsonPath("$.components.securitySchemes.bookBearer.scheme").value("bearer"));
    }

    @Test
    void failedAndReplayedProofNeverMintsAToken() throws Exception {
        String failed = issue();
        mvc.perform(verifyRequest(failed, "AA==")).andExpect(status().isUnauthorized());
        mvc.perform(verifyRequest(failed)).andExpect(status().isUnauthorized());
        String successful = issue();
        login(successful);
        mvc.perform(verifyRequest(successful)).andExpect(status().isUnauthorized());
    }

    private String issue() throws Exception {
        var response = mvc.perform(post("/api/auth/eds/challenge")
                        .contentType(MediaType.APPLICATION_JSON).content("{}"))
                .andExpect(status().isOk()).andExpect(header().string("Cache-Control", "no-store"))
                .andReturn().getResponse();
        return json.readTree(response.getContentAsString()).get("id").asText();
    }

    private String login(String challenge) throws Exception {
        var response = mvc.perform(verifyRequest(challenge)).andExpect(status().isOk())
                .andExpect(header().string("Cache-Control", "no-store"))
                .andExpect(jsonPath("$.expiresIn").value(300)).andReturn().getResponse();
        return json.readTree(response.getContentAsString()).get("accessToken").asText();
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder verifyRequest(String challenge)
            throws Exception {
        return verifyRequest(challenge, "Kg==");
    }

    private org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder verifyRequest(
            String challenge, String proof) throws Exception {
        return post("/api/auth/eds/verify").contentType(MediaType.APPLICATION_JSON)
                .content(json.writeValueAsString(Map.of("challengeId", challenge, "cmsBase64", proof)));
    }
}
