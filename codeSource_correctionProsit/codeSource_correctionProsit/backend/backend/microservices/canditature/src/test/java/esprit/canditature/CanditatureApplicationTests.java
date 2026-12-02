package esprit.canditature;

import com.fasterxml.jackson.databind.ObjectMapper;
import esprit.canditature.dto.*;
import esprit.canditature.exception.ResourceNotFoundException;
import esprit.canditature.feignClient.CandidatClient;
import esprit.canditature.feignClient.JobClient;
import feign.FeignException;
import feign.Request;
import feign.RetryableException;
import feign.codec.DecodeException;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.AutoConfigureMockMvc;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.annotation.DirtiesContext;
import org.springframework.test.web.servlet.MockMvc;

import java.nio.charset.StandardCharsets;
import java.time.LocalDate;
import java.util.Map;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest
@AutoConfigureMockMvc
@DirtiesContext(classMode = DirtiesContext.ClassMode.AFTER_EACH_TEST_METHOD)
class CanditatureApplicationTests {

    @Autowired
    private MockMvc mvc;

    @Autowired
    private ObjectMapper mapper;

    @MockBean
    private CandidatClient candidatClient;

    @MockBean
    private JobClient jobClient;

    private static Candidate sampleCandidate(Long id) {
        return new Candidate(
                id,
                "Badia",
                "Abouhdid",
                "badia@example.com",
                new Address(1L, "Avenue Habib Bourguiba", "12B", "1001", id)
        );
    }

    private static JobResponse sampleJob(Long id, boolean available) {
        return new JobResponse(
                id,
                "Java Spring Boot Developer",
                "Build microservices",
                available,
                LocalDate.of(2026, 9, 1),
                new CategoryResponse(1L, "Software Development", "Backend and frontend")
        );
    }

    private static Request dummyFeignRequest(String url) {
        return Request.create(Request.HttpMethod.GET, url, Map.of(), null, StandardCharsets.UTF_8, null);
    }

    @Test
    void demoGetCandidatReturnsRemoteCandidate() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidate(1L));

        mvc.perform(get("/mic3/candidature/candidat/1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.firstname").value("Badia"))
                .andExpect(jsonPath("$.address.zipCode").value("1001"));
    }

    @Test
    void createListFilterGetUpdateAndDeleteApplication() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidate(1L));
        when(candidatClient.findById(2L)).thenReturn(sampleCandidate(2L));
        when(jobClient.findById(10L)).thenReturn(sampleJob(10L, true));
        when(jobClient.findById(20L)).thenReturn(sampleJob(20L, true));

        // 1. Create with omitted applicationDate -> defaults to today
        String createdJson = mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":10,"motivation":"Very motivated"}
                                """))
                .andExpect(status().isCreated())
                .andExpect(header().string("Location", org.hamcrest.Matchers.endsWith("/mic3/candidature/applications/1")))
                .andExpect(jsonPath("$.id").value(1))
                .andExpect(jsonPath("$.applicationDate").value(LocalDate.now().toString()))
                .andExpect(jsonPath("$.candidate.firstname").value("Badia"))
                .andExpect(jsonPath("$.job.name").value("Java Spring Boot Developer"))
                .andReturn().getResponse().getContentAsString();

        long firstId = mapper.readTree(createdJson).get("id").asLong();

        // Create second application via gateway-compatible alias path
        mvc.perform(post("/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":2,"jobId":20,"motivation":"Excited to join","applicationDate":"2026-11-01"}
                                """))
                .andExpect(status().isCreated());

        // 2. List & filter
        mvc.perform(get("/mic3/candidature/applications"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(2));

        mvc.perform(get("/mic3/candidature/applications?candidateId=1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].candidate.id").value(1));

        mvc.perform(get("/mic3/candidature/applications?jobId=20"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.length()").value(1))
                .andExpect(jsonPath("$[0].job.id").value(20));

        // 3. Get one enriched
        mvc.perform(get("/mic3/candidature/applications/" + firstId))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivation").value("Very motivated"))
                .andExpect(jsonPath("$.candidate.email").value("badia@example.com"));

        // 4. Update motivation only
        mvc.perform(put("/mic3/candidature/applications/" + firstId)
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"motivation":"Updated motivation"}
                                """))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.motivation").value("Updated motivation"));

        // 5. Delete
        mvc.perform(delete("/mic3/candidature/applications/" + firstId))
                .andExpect(status().isNoContent());

        mvc.perform(get("/mic3/candidature/applications/" + firstId))
                .andExpect(status().isNotFound());
    }

    @Test
    void duplicateApplicationReturns409() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidate(1L));
        when(jobClient.findById(1L)).thenReturn(sampleJob(1L, true));

        String payload = """
                {"candidateId":1,"jobId":1,"motivation":"First try"}
                """;
        mvc.perform(post("/mic3/candidature/applications").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isCreated());

        mvc.perform(post("/mic3/candidature/applications").contentType(MediaType.APPLICATION_JSON).content(payload))
                .andExpect(status().isConflict());
    }

    @Test
    void unavailableJobReturns409() throws Exception {
        when(candidatClient.findById(1L)).thenReturn(sampleCandidate(1L));
        when(jobClient.findById(2L)).thenReturn(sampleJob(2L, false));

        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":2,"motivation":"Applying to closed job"}
                                """))
                .andExpect(status().isConflict());
    }

    @Test
    void futureDateReturns400() throws Exception {
        String tomorrow = LocalDate.now().plusDays(1).toString();
        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":1,"motivation":"Future","applicationDate":"%s"}
                                """.formatted(tomorrow)))
                .andExpect(status().isBadRequest());
    }

    @Test
    void remoteErrorMappingsReturn404And502And503() throws Exception {
        // 404 via FeignException.NotFound
        Request req = dummyFeignRequest("http://CANDIDAT/candidates/999");
        when(candidatClient.findById(999L))
                .thenThrow(new FeignException.NotFound("Not Found", req, null, null));

        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":999,"jobId":1,"motivation":"Unknown candidate"}
                                """))
                .andExpect(status().isNotFound());

        // 404 via ResourceNotFoundException (from FeignErrorDecoder)
        when(candidatClient.findById(1L)).thenReturn(sampleCandidate(1L));
        when(jobClient.findById(999L)).thenThrow(new ResourceNotFoundException("Remote resource not found in JobClient"));

        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":1,"jobId":999,"motivation":"Unknown job"}
                                """))
                .andExpect(status().isNotFound());

        // 503 via RetryableException (service stopped)
        when(candidatClient.findById(503L))
                .thenThrow(new RetryableException(503, "Connection refused", Request.HttpMethod.GET, (Long) null, req));

        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":503,"jobId":1,"motivation":"Service down"}
                                """))
                .andExpect(status().isServiceUnavailable());

        // 502 via DecodeException (unreadable JSON)
        when(candidatClient.findById(502L))
                .thenThrow(new DecodeException(200, "Invalid JSON", req));

        mvc.perform(post("/mic3/candidature/applications")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("""
                                {"candidateId":502,"jobId":1,"motivation":"Bad JSON"}
                                """))
                .andExpect(status().isBadGateway());
    }

    @Test
    void swaggerDocsAreExposed() throws Exception {
        mvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.info.title").value("Candidature Microservice API"))
                .andExpect(jsonPath("$.paths['/mic3/candidature/applications']").exists());
    }
}
