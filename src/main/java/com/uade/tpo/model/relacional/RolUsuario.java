package com.uade.tpo.model.relacional;

import java.util.Arrays;

public enum RolUsuario {
    EMPLEADO(1, 1),
    ADMINISTRADOR(2, 2);

    private final int id;
    private final int nivelPermisos;

    RolUsuario(int id, int nivelPermisos) {
        this.id = id;
        this.nivelPermisos = nivelPermisos;
    }

    public int id() {
        return id;
    }

    public int nivelPermisos() {
        return nivelPermisos;
    }

    public static RolUsuario fromId(Integer id) {
        if (id == null) {
            throw new IllegalArgumentException("El rol del usuario es obligatorio");
        }
        return Arrays.stream(values())
                .filter(role -> role.id == id)
                .findFirst()
                .orElseThrow(() -> new IllegalArgumentException(
                        "Rol de usuario inválido. Use EMPLEADO o ADMINISTRADOR"));
    }
}
