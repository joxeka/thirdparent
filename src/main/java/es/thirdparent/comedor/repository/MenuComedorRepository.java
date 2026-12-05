package es.thirdparent.comedor.repository;

import java.util.List;

import org.springframework.data.jpa.repository.JpaRepository;

import es.thirdparent.comedor.model.MenuComedor;

public interface MenuComedorRepository extends JpaRepository<MenuComedor, Long> {

    List<MenuComedor> findByFamiliaIdOrderByNombreAsc(Long familiaId);
}
