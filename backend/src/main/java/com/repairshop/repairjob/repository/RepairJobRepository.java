package com.repairshop.repairjob.repository;

import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.domain.RepairJobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.EntityGraph;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepairJobRepository extends JpaRepository<RepairJob, Long> {

    @EntityGraph(attributePaths = {"customer", "vehicle"})
    @Query("""
            select job from RepairJob job
            where (:status is null or job.status = :status)
                and (:customerId is null or job.customer.id = :customerId)
                and (:vehicleId is null or job.vehicle.id = :vehicleId)
                and (:search is null
                    or lower(job.reportedSymptoms) like lower(concat('%', :search, '%'))
                    or lower(coalesce(job.diagnostics, '')) like lower(concat('%', :search, '%'))
                    or lower(job.customer.fullName) like lower(concat('%', :search, '%'))
                    or lower(job.vehicle.make) like lower(concat('%', :search, '%'))
                    or lower(job.vehicle.model) like lower(concat('%', :search, '%'))
                    or lower(job.vehicle.licensePlate) like lower(concat('%', :search, '%'))
                    or lower(coalesce(job.vehicle.vin, '')) like lower(concat('%', :search, '%')))
            """)
    Page<RepairJob> search(
            @Param("status") RepairJobStatus status,
            @Param("customerId") Long customerId,
            @Param("vehicleId") Long vehicleId,
            @Param("search") String search,
            Pageable pageable);
}
