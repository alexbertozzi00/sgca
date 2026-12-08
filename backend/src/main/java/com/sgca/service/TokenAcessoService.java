package com.sgca.service;

import static com.sgca.utils.TextoUtils.limpar;

import com.sgca.exception.RecursoNaoEncontradoException;
import com.sgca.model.dto.NovoTokenAcessoRequest;
import com.sgca.model.dto.TokenAcessoCriadoResponse;
import com.sgca.model.dto.TokenAcessoDto;
import com.sgca.model.dto.TokenAutenticadoDto;
import com.sgca.model.entity.TokenAcesso;
import com.sgca.model.entity.Usuario;
import com.sgca.repository.TokenAcessoRepository;
import com.sgca.repository.UsuarioRepository;
import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.security.SecureRandom;
import java.util.Base64;
import java.util.HexFormat;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

/**
 * Tokens de acesso pessoais (agentes de IA externos via MCP). O token tem 256 bits aleatórios, então basta um
 * SHA-256 para guardá-lo; o valor em claro só existe na resposta da criação.
 */
@Service
@Transactional(readOnly = true)
@RequiredArgsConstructor
public class TokenAcessoService {

    static final String PREFIXO_TOKEN = "sgca_";
    private static final int BYTES_ALEATORIOS = 32;
    private static final int TAMANHO_PREFIXO_EXIBIDO = 12;
    private static final SecureRandom ALEATORIO = new SecureRandom();

    private final TokenAcessoRepository tokenAcessoRepository;
    private final UsuarioRepository usuarioRepository;

    public List<TokenAcessoDto> listar(UUID usuarioId) {
        return tokenAcessoRepository.findByUsuarioIdOrderByCriadoEmDesc(usuarioId).stream()
                .map(t ->
                        new TokenAcessoDto(t.getId(), t.getNome(), t.getPrefixo(), t.getCriadoEm(), t.getUltimoUsoEm()))
                .toList();
    }

    @Transactional
    public TokenAcessoCriadoResponse criar(UUID usuarioId, NovoTokenAcessoRequest request) {
        byte[] bytes = new byte[BYTES_ALEATORIOS];
        ALEATORIO.nextBytes(bytes);
        String token = PREFIXO_TOKEN + Base64.getUrlEncoder().withoutPadding().encodeToString(bytes);
        TokenAcesso salvo = tokenAcessoRepository.save(new TokenAcesso(
                usuarioId, limpar(request.nome()), token.substring(0, TAMANHO_PREFIXO_EXIBIDO), hash(token)));
        return new TokenAcessoCriadoResponse(
                salvo.getId(), salvo.getNome(), salvo.getPrefixo(), salvo.getCriadoEm(), token);
    }

    /** Revoga apagando o token. Token de outro operador responde 404, sem revelar que existe. */
    @Transactional
    public void revogar(UUID usuarioId, UUID id) {
        TokenAcesso token = tokenAcessoRepository
                .findByIdAndUsuarioId(id, usuarioId)
                .orElseThrow(() -> new RecursoNaoEncontradoException("Token de acesso não encontrado."));
        tokenAcessoRepository.delete(token);
    }

    /**
     * Dono ativo do token e o id do token, registrando o uso. Vazio se o token não existir ou o operador estiver
     * inativo.
     */
    @Transactional
    public Optional<TokenAutenticadoDto> autenticar(String token) {
        if (!token.startsWith(PREFIXO_TOKEN)) {
            return Optional.empty();
        }
        return tokenAcessoRepository
                .findByHash(hash(token))
                .flatMap(encontrado -> usuarioRepository
                        .findById(encontrado.getUsuarioId())
                        .filter(Usuario::isAtivo)
                        .map(usuario -> {
                            encontrado.registrarUso();
                            return new TokenAutenticadoDto(usuario, encontrado.getId());
                        }));
    }

    private static String hash(String token) {
        try {
            byte[] resumo = MessageDigest.getInstance("SHA-256").digest(token.getBytes(StandardCharsets.UTF_8));
            return HexFormat.of().formatHex(resumo);
        } catch (NoSuchAlgorithmException e) {
            throw new IllegalStateException("SHA-256 indisponível na JVM", e);
        }
    }
}
