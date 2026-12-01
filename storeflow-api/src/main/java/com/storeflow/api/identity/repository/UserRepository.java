package com.storeflow.api.identity.repository;

import com.storeflow.api.identity.entity.User;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface UserRepository extends JpaRepository<User, Long> {
    Optional<User> findByEmail(String email); //buscar un usuario para comprobar sus credenciales

    boolean existsByEmail(String email); //comprueba si un correo ya esta registrado
}
