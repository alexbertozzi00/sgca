package com.sgca.controller;

import com.sgca.model.dto.AmeacaResponse;
import com.sgca.model.dto.AmeacaResumoDto;
import com.sgca.model.dto.AvaliacaoResponse;
import com.sgca.model.dto.EditarAmeacaRequest;
import com.sgca.model.dto.NovaAmeacaRequest;
import com.sgca.model.dto.NovaAvaliacaoRequest;
import com.sgca.model.enums.OrigemAvaliacao;
import com.sgca.security.UsuarioAutenticado;
import com.sgca.service.AmeacaService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/threats")
@RequiredArgsConstructor
public class AmeacaController {

    private final AmeacaService ameacaService;

    @GetMapping
    public List<AmeacaResumoDto> listar(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @RequestParam(defaultValue = "false") boolean arquivadas) {
        return ameacaService.listar(usuario.getId(), arquivadas);
    }

    @PostMapping
    public ResponseEntity<AmeacaResponse> criar(
            @AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody NovaAmeacaRequest request) {
        AmeacaResponse criada = ameacaService.criar(usuario.getId(), OrigemAvaliacao.MANUAL, null, request);
        return ResponseEntity.created(URI.create("/api/v1/threats/" + criada.id()))
                .body(criada);
    }

    @GetMapping("/{id}")
    public AmeacaResponse buscar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return ameacaService.buscar(usuario.getId(), id);
    }

    @PutMapping("/{id}")
    public AmeacaResponse editar(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody EditarAmeacaRequest request) {
        return ameacaService.editar(usuario.getId(), id, request);
    }

    @PostMapping("/{id}/assessments")
    @ResponseStatus(HttpStatus.CREATED)
    public AvaliacaoResponse reavaliar(
            @AuthenticationPrincipal UsuarioAutenticado usuario,
            @PathVariable UUID id,
            @Valid @RequestBody NovaAvaliacaoRequest request) {
        return ameacaService.reavaliar(usuario.getId(), id, request);
    }

    @PostMapping("/{id}/archive")
    public AmeacaResponse arquivar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return ameacaService.arquivar(usuario.getId(), id);
    }

    @PostMapping("/{id}/restore")
    public AmeacaResponse restaurar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return ameacaService.restaurar(usuario.getId(), id);
    }

    @DeleteMapping("/{id}")
    @ResponseStatus(HttpStatus.NO_CONTENT)
    public void excluir(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        ameacaService.excluir(usuario.getId(), id);
    }
}
