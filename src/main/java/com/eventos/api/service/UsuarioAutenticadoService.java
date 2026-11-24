package com.eventos.api.service;

import com.eventos.api.exception.AcessoNegadoException;
import com.eventos.api.exception.CredenciaisInvalidasException;
import com.eventos.api.model.Evento;
import com.eventos.api.model.Inscricao;
import com.eventos.api.model.Perfil;
import com.eventos.api.model.Usuario;
import com.eventos.api.repository.UsuarioRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.stereotype.Service;

@Service
@RequiredArgsConstructor
public class UsuarioAutenticadoService {

    private final UsuarioRepository usuarioRepository;

    public Usuario getUsuarioAtual() {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        if (auth == null || !auth.isAuthenticated() || auth.getName() == null) {
            throw new CredenciaisInvalidasException("Usuário não autenticado.");
        }
        Usuario usuario = usuarioRepository.findByEmailIgnoreCase(auth.getName())
                .orElseThrow(() -> new CredenciaisInvalidasException("Usuário autenticado não encontrado."));
        if (!usuario.isAtivo()) {
            throw new AcessoNegadoException("Usuário inativo não possui permissão para realizar operações.");
        }
        return usuario;
    }

    public boolean isAdmin(Usuario usuario) {
        return usuario.getPerfil() == Perfil.ADMIN;
    }

    public void exigirProprioUsuarioOuAdmin(Long usuarioIdAlvo, String mensagem) {
        Usuario atual = getUsuarioAtual();
        if (!isAdmin(atual) && !atual.getId().equals(usuarioIdAlvo)) {
            throw new AcessoNegadoException(mensagem);
        }
    }

    public void exigirOrganizadorDoEventoOuAdmin(Evento evento, String mensagem) {
        Usuario atual = getUsuarioAtual();
        if (!isAdmin(atual) && !evento.getOrganizador().getId().equals(atual.getId())) {
            throw new AcessoNegadoException(mensagem);
        }
    }

    public void exigirAcessoAInscricao(Inscricao inscricao) {
        Usuario atual = getUsuarioAtual();
        if (isAdmin(atual)) {
            return;
        }
        if (atual.getPerfil() == Perfil.PARTICIPANTE
                && inscricao.getUsuario().getId().equals(atual.getId())) {
            return;
        }
        if (atual.getPerfil() == Perfil.ORGANIZADOR
                && inscricao.getEvento().getOrganizador().getId().equals(atual.getId())) {
            return;
        }
        throw new AcessoNegadoException("Você não tem permissão para acessar este recurso.");
    }
}