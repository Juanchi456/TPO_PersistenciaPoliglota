package com.uade.tpo.repository;

import com.uade.tpo.model.relacional.Usuario;

import java.util.Optional;

public interface UsuarioRepository extends CrudRepository<Usuario, Integer> {
    default Optional<Usuario> findByEmail(String email) {
        return findAll().stream().filter(u -> u.getEmail() != null && u.getEmail().equalsIgnoreCase(email)).findFirst();
    }
}
