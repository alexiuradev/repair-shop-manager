package com.repairshop.repairjob.repository;

import com.repairshop.repairjob.domain.RepairJob;
import com.repairshop.repairjob.domain.RepairJobStatus;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface RepairJobRepository extends JpaRepository<RepairJob, Long> {

    @Query("""
            select job from RepairJob job
            where (:status is null or job.status = :status)
                and (:customerId is null or job.customer.id = :customerId)
                and (:vehicleId is null or job.vehicle.id = :vehicleId)
            """)
    Page<RepairJob> search(
            @Param("status") RepairJobStatus status,
            @Param("customerId") Long customerId,
            @Param("vehicleId") Long vehicleId,
            Pageable pageable);
}
