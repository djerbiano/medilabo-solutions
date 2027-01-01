package com.medilabo.front;

import com.medilabo.front.client.AssessmentClient;
import com.medilabo.front.client.NoteClient;
import com.medilabo.front.client.PatientClient;
import com.medilabo.front.config.SecurityConfig;
import com.medilabo.front.controller.PatientController;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.webmvc.test.autoconfigure.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.security.test.context.support.WithMockUser;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestBuilders.formLogin;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.authenticated;
import static org.springframework.security.test.web.servlet.response.SecurityMockMvcResultMatchers.unauthenticated;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.view;

// Vérifie que les patients sont protégés par la page de connexion
// properties = un identifiant et un mot de passe inventés pour le test, à la place de ceux du .env
@WebMvcTest(controllers = PatientController.class,
        properties = {"spring.security.user.name=medecin", "spring.security.user.password=test"})
@Import(SecurityConfig.class)
class SecurityTest {
    @Autowired
    private MockMvc mockMvc;

    @MockitoBean
    private PatientClient patientClient;
    @MockitoBean
    private NoteClient noteClient;
    @MockitoBean
    private AssessmentClient assessmentClient;

    // Sans connexion, le visiteur est renvoyé vers la page de connexion
    // accept(TEXT_HTML) = demande une page HTML, comme un navigateur
    @Test
    void patients_withoutLogin() throws Exception {
        mockMvc.perform(get("/patients").accept(MediaType.TEXT_HTML))
                .andExpect(redirectedUrl("/login"));
    }

    // La page de connexion et son style sont visibles sans connexion
    @Test
    void loginPage_withoutLogin() throws Exception {
        mockMvc.perform(get("/login"))
                .andExpect(status().isOk())
                .andExpect(view().name("login"));
        mockMvc.perform(get("/css/style.css"))
                .andExpect(status().isOk());
    }

    // WithMockUser = fait comme si un utilisateur était déjà connecté
    @Test
    @WithMockUser
    void patients_withLogin() throws Exception {
        mockMvc.perform(get("/patients"))
                .andExpect(status().isOk());
    }

    // formLogin = remplit et envoie la page de connexion
    @Test
    void login_goodPassword() throws Exception {
        mockMvc.perform(formLogin().user("medecin").password("test"))
                .andExpect(authenticated());
    }

    @Test
    void login_wrongPassword() throws Exception {
        mockMvc.perform(formLogin().user("medecin").password("faux"))
                .andExpect(unauthenticated());
    }
}
