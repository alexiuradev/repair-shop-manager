package com.repairshop.repairjob.repository;

import com.repairshop.repairjob.domain.Estimate;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface EstimateRepository extends JpaRepository<Estimate, Long> {

    List<Estimate> findAllByRepairJobIdOrderByVersionAsc(Long repairJobId);

    Optional<Estimate> findByIdAndRepairJobId(Long id, Long repairJobId);

    Optional<Estimate> findTopByRepairJobIdOrderByVersionDesc(Long repairJobId);
}
