package gr.aueb.cf.best.api;

import gr.aueb.cf.best.authentication.CustomUserDetailsService;
import gr.aueb.cf.best.authentication.JwtService;
import gr.aueb.cf.best.core.exceptions.EntityInvalidStateException;
import gr.aueb.cf.best.core.exceptions.EntityNotAuthorizedException;
import gr.aueb.cf.best.core.exceptions.EntityNotFoundException;
import gr.aueb.cf.best.core.filters.TopicFilters;
import gr.aueb.cf.best.dto.PageDTO;
import gr.aueb.cf.best.dto.TopicReadOnlyDTO;
import gr.aueb.cf.best.dto.UserSummaryDTO;
import gr.aueb.cf.best.model.TopicStatus;
import gr.aueb.cf.best.service.ITopicService;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.data.domain.Pageable;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.time.Instant;
import java.util.List;
import java.util.UUID;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(TopicRestController.class)
@AutoConfigureMockMvc(addFilters = false)
class TopicRestControllerTest {
    @Autowired private MockMvc mockMvc;

    @MockitoBean private ITopicService topicService;
    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    private static final UUID TOPIC = UUID.fromString("0b3c3a8e-0000-4000-8000-000000000001");

    private static final TopicReadOnlyDTO GRAPHS = new TopicReadOnlyDTO(
            TOPIC.toString(), "Graph databases", "Compare Neo4j and MySQL",
            new UserSummaryDTO("8f6c1c1e-0000-4000-8000-000000000001", "Maria Papadaki"), null,
            1L, "Informatics", "2026-2027", 1, "CATALOGUE", "OPEN", Instant.parse("2026-12-07T10:00:00Z"));

    private static final String VALID_TOPIC = """
            {"title": "Graph databases", "description": "Compare Neo4j and MySQL",
             "academicYear": "2026-2027", "maxStudents": 1}
            """;

    @Test
    void filtersAndPagingAreBoundFromTheQueryString() throws Exception {
        when(topicService.getTopics(any(), any(), any())).thenReturn(new PageDTO<>(List.of(GRAPHS), 0, 5, 1, 1));

        mockMvc.perform(get("/api/topics")
                        .param("q", "graph").param("departmentId", "1").param("status", "OPEN")
                        .param("page", "0").param("size", "5"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.content[0].title").value("Graph databases"))
                .andExpect(jsonPath("$.content[0].supervisor.fullName").value("Maria Papadaki"))
                .andExpect(jsonPath("$.totalElements").value(1));

        ArgumentCaptor<TopicFilters> filters = ArgumentCaptor.forClass(TopicFilters.class);
        ArgumentCaptor<Pageable> pageable = ArgumentCaptor.forClass(Pageable.class);
        verify(topicService).getTopics(filters.capture(), pageable.capture(), any());
        assertThat(filters.getValue().q()).isEqualTo("graph");
        assertThat(filters.getValue().departmentId()).isEqualTo(1L);
        assertThat(filters.getValue().status()).isEqualTo(TopicStatus.OPEN);
        assertThat(pageable.getValue().getPageSize()).isEqualTo(5);
    }

    @Test
    void createReturns201() throws Exception {
        when(topicService.createTopic(any(), any())).thenReturn(GRAPHS);

        mockMvc.perform(post("/api/topics").contentType(MediaType.APPLICATION_JSON).content(VALID_TOPIC))
                .andExpect(status().isCreated())
                .andExpect(jsonPath("$.uuid").value(TOPIC.toString()));
    }

    @Test
    void createRejectsInvalidFields() throws Exception {
        String invalid = """
                {"title": "", "description": "D", "academicYear": "2026", "maxStudents": 0}
                """;

        mockMvc.perform(post("/api/topics").contentType(MediaType.APPLICATION_JSON).content(invalid))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.title").exists())
                .andExpect(jsonPath("$.errors.academicYear").exists())
                .andExpect(jsonPath("$.errors.maxStudents").exists());
        verify(topicService, never()).createTopic(any(), any());
    }

    @Test
    void anInvisibleTopicIs404() throws Exception {
        when(topicService.getTopic(eq(TOPIC), any()))
                .thenThrow(new EntityNotFoundException("ThesisTopic", "Thesis topic not found"));

        mockMvc.perform(get("/api/topics/{uuid}", TOPIC))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.code").value("ThesisTopicNotFound"));
    }

    @Test
    void someoneElsesTopicIs403() throws Exception {
        when(topicService.updateTopic(eq(TOPIC), any(), any()))
                .thenThrow(new EntityNotAuthorizedException("ThesisTopic", "Only the supervisor can change this topic"));

        mockMvc.perform(put("/api/topics/{uuid}", TOPIC).contentType(MediaType.APPLICATION_JSON)
                        .content("{\"title\": \"T\", \"description\": \"D\", \"maxStudents\": 1}"))
                .andExpect(status().isForbidden())
                .andExpect(jsonPath("$.code").value("ThesisTopicNotAuthorized"));
    }

    @Test
    void archivingATopicWithActiveThesesIs409() throws Exception {
        when(topicService.archiveTopic(eq(TOPIC), any()))
                .thenThrow(new EntityInvalidStateException("ThesisTopic", "A topic with active theses cannot be archived"));

        mockMvc.perform(post("/api/topics/{uuid}/archive", TOPIC))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("ThesisTopicInvalidState"));
    }
}
