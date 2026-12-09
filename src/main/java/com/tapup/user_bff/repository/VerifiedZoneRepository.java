package com.tapup.user_bff.repository;

import com.tapup.user_bff.model.caas.VerifiedZone;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;
import org.springframework.stereotype.Repository;

import java.util.List;
import java.util.Optional;

@Repository
public interface VerifiedZoneRepository extends JpaRepository<VerifiedZone, Long> {

    Optional<VerifiedZone> findByH3CellId(String h3CellId);

    List<VerifiedZone> findByH3CellIdIn(List<String> h3CellIds);

    @Query("SELECT COALESCE(SUM(vz.verifiedRetailerCount), 0) FROM VerifiedZone vz WHERE vz.h3CellId IN :cellIds")
    Integer sumVerifiedCountByCellIds(@Param("cellIds") List<String> cellIds);

    @Query("SELECT vz FROM VerifiedZone vz WHERE vz.verifiedRetailerCount > 0 ORDER BY vz.verifiedRetailerCount DESC")
    List<VerifiedZone> findAllActiveZones();

}