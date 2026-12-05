package es.thirdparent.cuentas.repository;

import org.springframework.data.jpa.repository.JpaRepository;

import es.thirdparent.cuentas.model.Familia;

public interface FamiliaRepository extends JpaRepository<Familia, Long> {
}
