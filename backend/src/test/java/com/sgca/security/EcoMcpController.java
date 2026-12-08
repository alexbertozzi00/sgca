package com.sgca.security;

import com.sgca.model.dto.UsuarioAtualResponse;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RestController;

/** Rota só de teste dentro de {@code /mcp/**}: devolve quem a cadeia do MCP autenticou. */
@RestController
class EcoMcpController {

    @GetMapping("/mcp/eco")
    UsuarioAtualResponse eco(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return new UsuarioAtualResponse(usuario.getId(), usuario.getUsername(), usuario.getNomeExibicao());
    }
}
