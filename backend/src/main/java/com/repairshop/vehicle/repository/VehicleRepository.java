package com.repairshop.vehicle.repository;

import com.repairshop.vehicle.domain.Vehicle;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface VehicleRepository extends JpaRepository<Vehicle, Long> {

    boolean existsByCustomerId(Long customerId);

    boolean existsByVinIgnoreCase(String vin);

    boolean existsByVinIgnoreCaseAndIdNot(String vin, Long id);

    boolean existsByLicensePlateIgnoreCaseAndPlateRegionIgnoreCase(String licensePlate, String plateRegion);

    boolean existsByLicensePlateIgnoreCaseAndPlateRegionIgnoreCaseAndIdNot(
            String licensePlate, String plateRegion, Long id);

    @EntityGraph(attributePaths = "customer")
    @Query("""
            select v from Vehicle v
            where (:search is null
                or lower(v.licensePlate) like lower(concat('%', :search, '%'))
                or lower(coalesce(v.vin, '')) like lower(concat('%', :search, '%')))
                and (:customerId is null or v.customer.id = :customerId)
            """)
    Page<Vehicle> search(
            @Param("search") String search,
            @Param("customerId") Long customerId,
            Pageable pageable);
}
