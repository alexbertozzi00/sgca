package com.sgca.controller;

import com.sgca.model.dto.NovoTokenAcessoRequest;
import com.sgca.model.dto.TokenAcessoCriadoResponse;
import com.sgca.model.dto.TokenAcessoDto;
import com.sgca.security.UsuarioAutenticado;
import com.sgca.service.TokenAcessoService;
import jakarta.validation.Valid;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

/** Gestão dos tokens pessoais. Só com sessão: um token não consegue criar nem revogar outros tokens. */
@RestController
@RequestMapping("/api/v1/access-tokens")
@RequiredArgsConstructor
public class TokenAcessoController {

    private final TokenAcessoService tokenAcessoService;

    @GetMapping
    public List<TokenAcessoDto> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return tokenAcessoService.listar(usuario.getId());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public TokenAcessoCriadoResponse criar(
            @AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody NovoTokenAcessoRequest request) {
        return tokenAcessoService.criar(usuario.getId(), request);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void revogar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        tokenAcessoService.revogar(usuario.getId(), id);
    }
}
