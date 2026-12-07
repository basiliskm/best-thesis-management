package gr.aueb.cf.best.api;

import gr.aueb.cf.best.authentication.CustomUserDetailsService;
import gr.aueb.cf.best.authentication.JwtService;
import gr.aueb.cf.best.dto.DepartmentReadOnlyDTO;
import gr.aueb.cf.best.service.ILookupService;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import java.util.List;

import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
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
    void departmentsAreReturnedAsJson() throws Exception {
        when(lookupService.getAllDepartments()).thenReturn(List.of(
                new DepartmentReadOnlyDTO(1L, "Informatics", 1L, "Athens University of Economics and Business")));

        mockMvc.perform(get("/api/departments"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$[0].name").value("Informatics"))
                .andExpect(jsonPath("$[0].universityName").value("Athens University of Economics and Business"));
    }
}
