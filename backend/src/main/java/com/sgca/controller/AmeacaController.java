package com.sgca.controller;

import com.sgca.model.dto.AmeacaResponse;
import com.sgca.model.dto.AmeacaResumoDto;
import com.sgca.model.dto.NovaAmeacaRequest;
import com.sgca.security.UsuarioAutenticado;
import com.sgca.service.AmeacaService;
import jakarta.validation.Valid;
import java.net.URI;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.annotation.AuthenticationPrincipal;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/threats")
@RequiredArgsConstructor
public class AmeacaController {

    private final AmeacaService ameacaService;

    @GetMapping
    public List<AmeacaResumoDto> listar(@AuthenticationPrincipal UsuarioAutenticado usuario) {
        return ameacaService.listar(usuario.getId());
    }

    @PostMapping
    public ResponseEntity<AmeacaResponse> criar(
            @AuthenticationPrincipal UsuarioAutenticado usuario, @Valid @RequestBody NovaAmeacaRequest request) {
        AmeacaResponse criada = ameacaService.criar(usuario.getId(), request);
        return ResponseEntity.created(URI.create("/api/v1/threats/" + criada.id()))
                .body(criada);
    }

    @GetMapping("/{id}")
    public AmeacaResponse buscar(@AuthenticationPrincipal UsuarioAutenticado usuario, @PathVariable UUID id) {
        return ameacaService.buscar(usuario.getId(), id);
    }
}
