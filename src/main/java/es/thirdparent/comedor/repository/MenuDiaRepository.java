package es.thirdparent.comedor.repository;

import java.time.LocalDate;
import java.util.Collection;
import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import es.thirdparent.comedor.model.MenuDia;

public interface MenuDiaRepository extends JpaRepository<MenuDia, Long> {

    Optional<MenuDia> findByMenuIdAndFecha(Long menuId, LocalDate fecha);

    List<MenuDia> findByMenuIdInAndFechaBetweenOrderByFechaAsc(Collection<Long> menus, LocalDate desde,
            LocalDate hasta);
}
