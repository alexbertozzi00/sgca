package com.sgca.controller;

import com.sgca.model.dto.UsuarioAtualResponse;
import com.sgca.security.UsuarioAutenticado;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/** Login e logout são tratados pelo filtro do Spring Security (ver security/SegurancaConfig). */
@RestController
@RequestMapping("/api/v1/auth")
public class AutenticacaoController {

    @GetMapping("/me")
    public UsuarioAtualResponse buscarUsuarioAtual(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return new UsuarioAtualResponse(usuario.getId(), usuario.getUsername(), usuario.getNomeExibicao());
    }

    /** Força a emissão do cookie XSRF-TOKEN antes da primeira requisição mutável (ex.: login). */
    @GetMapping("/csrf")
    public ResponseEntity<Void> emitirTokenCsrf(CsrfToken token) {
        token.getToken();
        return ResponseEntity.noContent().build();
    }
}
