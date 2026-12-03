package com.sgca.controller;

import static org.hamcrest.Matchers.contains;
import static org.hamcrest.Matchers.hasSize;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.sgca.IntegrationTest;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.test.context.support.WithUserDetails;
import org.springframework.test.web.servlet.MockMvc;

@IntegrationTest
@WithUserDetails(IntegrationTest.OPERADOR)
class MetodologiaControllerIntegrationTest {

    @Autowired
    MockMvc mvc;

    @Test
    void metodologiaAtualExpoeCatalogoCompleto() throws Exception {
        mvc.perform(get("/api/v1/methodology/current"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value("0.1"))
                .andExpect(jsonPath("$.status").value("ATIVA"))
                .andExpect(jsonPath("$.referenciaEspecificacao").value("docs/methodology/sgca-v0.1.md"))
                .andExpect(jsonPath("$.niveisAmeaca", hasSize(10)))
                .andExpect(jsonPath("$.niveisAmeaca[6].codigo").value("DRAGON"))
                .andExpect(jsonPath("$.niveisAmeaca[6].ordem").value(7))
                .andExpect(jsonPath("$.niveisAmeaca[6].nome").value("Dragão"))
                .andExpect(jsonPath("$.niveisAmeaca[6].cor").value("#D65A46"))
                .andExpect(jsonPath("$.atributos", hasSize(8)))
                .andExpect(jsonPath("$.atributos[0].codigo").value("IMPACT"))
                .andExpect(jsonPath("$.atributos[0].ordemExibicao").value(1))
                .andExpect(jsonPath("$.atributos[0].notaMinima").value(0))
                .andExpect(jsonPath("$.atributos[0].notaMaxima").value(10))
                .andExpect(
                        jsonPath("$.tiposClassificacao[*].codigo").value(contains("ABSOLUTA", "RELATIVA", "POTENCIAL")))
                .andExpect(jsonPath("$.dominios", hasSize(8)))
                .andExpect(jsonPath("$.contencao[*].codigo")
                        .value(contains("EASY", "MODERATE", "DIFFICULT", "EXTREME", "UNDETERMINED")))
                .andExpect(jsonPath("$.comportamento", hasSize(5)))
                .andExpect(jsonPath("$.estadosAmeaca[*].codigo")
                        .value(contains("ACTIVE", "IN_CONTAINMENT", "CONTAINED", "NEUTRALIZED")));
    }

    @Test
    void buscaMetodologiaPorVersao() throws Exception {
        mvc.perform(get("/api/v1/methodologies/0.1"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.versao").value("0.1"));
    }

    @Test
    void versaoInexistenteRetorna404ComProblemDetail() throws Exception {
        mvc.perform(get("/api/v1/methodologies/9.9"))
                .andExpect(status().isNotFound())
                .andExpect(jsonPath("$.status").value(404))
                .andExpect(jsonPath("$.detail").value("Metodologia não encontrada."));
    }
}
