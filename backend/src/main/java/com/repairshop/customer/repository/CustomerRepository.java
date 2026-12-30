package com.repairshop.customer.repository;

import com.repairshop.customer.domain.Customer;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface CustomerRepository extends JpaRepository<Customer, Long> {

    boolean existsByEmailIgnoreCase(String email);

    boolean existsByEmailIgnoreCaseAndIdNot(String email, Long id);

    @Query("""
            select c from Customer c
            where (:search is null
                or lower(c.fullName) like lower(concat('%', :search, '%'))
                or lower(coalesce(c.email, '')) like lower(concat('%', :search, '%'))
                or lower(coalesce(c.phone, '')) like lower(concat('%', :search, '%')))
            """)
    Page<Customer> search(@Param("search") String search, Pageable pageable);
}
