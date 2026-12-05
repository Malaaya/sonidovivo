package com.duoc.sonidovivo;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.delete;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.security.web.FilterChainProxy;
import org.springframework.test.context.ActiveProfiles;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

@SpringBootTest
@ActiveProfiles("test")
class CatalogoSecurityTest {

    @Autowired
    private WebApplicationContext applicationContext;

    @Autowired
    private FilterChainProxy securityFilterChain;

    private MockMvc mockMvc;

    @BeforeEach
    void setUp() {
        mockMvc = MockMvcBuilders.webAppContextSetup(applicationContext)
                .addFilters(securityFilterChain)
                .build();
    }

    @Test
    void permiteLecturasDeProductosYCategoriasSinAutenticacion() throws Exception {
        mockMvc.perform(get("/api/v1/productos"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/productos").param("categoriaId", "999999"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/productos/999999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/api/v1/categorias"))
                .andExpect(status().isOk());
        mockMvc.perform(get("/api/v1/categorias/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void permitePasarSeguridadALecturasSinPrefijoApiV1() throws Exception {
        mockMvc.perform(get("/productos"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/productos/999999"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/categorias"))
                .andExpect(status().isNotFound());
        mockMvc.perform(get("/categorias/999999"))
                .andExpect(status().isNotFound());
    }

    @Test
    void mantieneProtegidasLasEscriturasYLecturasPrivadas() throws Exception {
        mockMvc.perform(post("/api/v1/productos"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(post("/productos"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/categorias/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/categorias/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/productos/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/productos/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/usuarios"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/usuarios/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/usuarios/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(get("/api/v1/boletas"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(put("/api/v1/boletas/1"))
                .andExpect(status().isUnauthorized());
        mockMvc.perform(delete("/api/v1/boletas/1"))
                .andExpect(status().isUnauthorized());
    }

    @Test
    void mantieneSwaggerPublico() throws Exception {
        mockMvc.perform(get("/swagger-ui.html"))
                .andExpect(status().is3xxRedirection());
        mockMvc.perform(get("/v3/api-docs"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.paths['/api/v1/usuarios/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/usuarios/{id}'].delete").exists())
                .andExpect(jsonPath("$.paths['/api/v1/boletas/{id}'].put").exists())
                .andExpect(jsonPath("$.paths['/api/v1/boletas/{id}'].delete").exists());
    }
}
