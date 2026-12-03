package com.sgca.controller;

import com.sgca.model.dto.MetodologiaResponse;
import com.sgca.model.dto.MetodologiaResumoDto;
import com.sgca.service.MetodologiaService;
import java.util.List;
import lombok.RequiredArgsConstructor;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/v1/methodologies")
@RequiredArgsConstructor
public class MetodologiaController {

    private final MetodologiaService metodologiaService;

    @GetMapping
    public List<MetodologiaResumoDto> listarDisponiveis() {
        return metodologiaService.listarDisponiveis();
    }

    @GetMapping("/{codigo}")
    public MetodologiaResponse buscarVersaoAtual(@PathVariable String codigo) {
        return metodologiaService.buscarVersaoAtual(codigo);
    }

    @GetMapping("/{codigo}/versions/{versao}")
    public MetodologiaResponse buscarVersao(@PathVariable String codigo, @PathVariable String versao) {
        return metodologiaService.buscarVersao(codigo, versao);
    }
}
