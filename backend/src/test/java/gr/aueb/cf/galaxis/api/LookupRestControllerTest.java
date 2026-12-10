package gr.aueb.cf.galaxis.api;

import gr.aueb.cf.galaxis.authentication.CustomUserDetailsService;
import gr.aueb.cf.galaxis.authentication.JwtService;
import gr.aueb.cf.galaxis.core.exceptions.EntityAlreadyExistsException;
import gr.aueb.cf.galaxis.dto.CategoryReadOnlyDTO;
import gr.aueb.cf.galaxis.dto.CompanyReadOnlyDTO;
import gr.aueb.cf.galaxis.service.ILookupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(LookupRestController.class)
@AutoConfigureMockMvc(addFilters = false)
class LookupRestControllerTest {
    @Autowired private MockMvc mockMvc;

    @MockitoBean private ILookupService lookupService;

    @MockitoBean private JwtService jwtService;
    @MockitoBean private CustomUserDetailsService userDetailsService;

    @Test
    void categoriesAreReturnedAsJson() throws Exception {
        when(lookupService.getAllCategories()).thenReturn(List.of(
                new CategoryReadOnlyDTO(1L, "CAT_BACKEND", "Backend", "Backend", "server"), new CategoryReadOnlyDTO(2L, "CAT_FRONTEND", "Frontend", "Frontend", "browser")));

        mockMvc.perform(get("/api/categories"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Backend"))
                .andExpect(jsonPath("$[1].id").value(2));
    }

    @Test
    void companiesAreReturnedAsJson() throws Exception {
        when(lookupService.getAllCompanies()).thenReturn(List.of(
                new CompanyReadOnlyDTO(1L, "Acme", "Software house", "https://acme.example", List.of(5L), null)));

        mockMvc.perform(get("/api/companies"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Acme"))
                .andExpect(jsonPath("$[0].website").value("https://acme.example"));
    }

    @Test
    void aCompanyWebsiteMustBeAUrl() throws Exception {
        mockMvc.perform(post("/api/companies").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Acme\", \"website\": \"acme\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.website").exists());
        verify(lookupService, never()).createCompany(any());
    }

    @Test
    void aNewCompanyNeedsAValidTaxNumber() throws Exception {
        mockMvc.perform(post("/api/companies").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Acme\", \"vatNumber\": \"123456789\"}"))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.errors.vatNumber").exists());
        verify(lookupService, never()).createCompany(any());
    }

    @Test
    void aDuplicateCategoryIs409() throws Exception {
        when(lookupService.createCategory(any()))
                .thenThrow(new EntityAlreadyExistsException("Category", "Category Backend already exists"));

        mockMvc.perform(post("/api/categories").contentType(MediaType.APPLICATION_JSON)
                        .content("{\"name\": \"Backend\"}"))
                .andExpect(status().isConflict())
                .andExpect(jsonPath("$.code").value("CategoryAlreadyExists"));
    }
}
