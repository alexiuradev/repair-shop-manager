package com.repairshop.customer.service;

import com.repairshop.common.service.ConflictException;
import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.customer.api.CustomerRequest;
import com.repairshop.customer.api.CustomerResponse;
import com.repairshop.customer.domain.Customer;
import com.repairshop.customer.repository.CustomerRepository;
import com.repairshop.vehicle.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional
public class CustomerService {

    private final CustomerRepository customerRepository;
    private final VehicleRepository vehicleRepository;

    public CustomerService(CustomerRepository customerRepository, VehicleRepository vehicleRepository) {
        this.customerRepository = customerRepository;
        this.vehicleRepository = vehicleRepository;
    }

    public CustomerResponse create(CustomerRequest request) {
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, null);

        Customer customer = new Customer(
                request.fullName().trim(),
                email,
                normalizeOptional(request.phone()));
        return toResponse(customerRepository.save(customer));
    }

    @Transactional(readOnly = true)
    public Page<CustomerResponse> search(String search, Pageable pageable) {
        return customerRepository.search(normalizeSearch(search), pageable).map(CustomerService::toResponse);
    }

    @Transactional(readOnly = true)
    public CustomerResponse get(Long id) {
        return toResponse(findCustomer(id));
    }

    public CustomerResponse update(Long id, CustomerRequest request) {
        Customer customer = findCustomer(id);
        String email = normalizeEmail(request.email());
        ensureEmailAvailable(email, id);
        customer.update(
                request.fullName().trim(),
                email,
                normalizeOptional(request.phone()));
        return toResponse(customerRepository.save(customer));
    }

    public void delete(Long id) {
        Customer customer = findCustomer(id);
        if (vehicleRepository.existsByCustomerId(id)) {
            throw new ConflictException("Customer cannot be deleted while vehicles are registered.");
        }
        customerRepository.delete(customer);
    }

    private Customer findCustomer(Long id) {
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer " + id + " was not found."));
    }

    private void ensureEmailAvailable(String email, Long currentId) {
        if (email == null) {
            return;
        }
        boolean exists = currentId == null
                ? customerRepository.existsByEmailIgnoreCase(email)
                : customerRepository.existsByEmailIgnoreCaseAndIdNot(email, currentId);
        if (exists) {
            throw new ConflictException("A customer with that email already exists.");
        }
    }

    private static String normalizeEmail(String email) {
        String normalized = normalizeOptional(email);
        return normalized == null ? null : normalized.toLowerCase(Locale.ROOT);
    }

    private static String normalizeOptional(String value) {
        if (value == null || value.isBlank()) {
            return null;
        }
        return value.trim();
    }

    private static String normalizeSearch(String search) {
        return search == null || search.isBlank() ? null : search.trim();
    }

    private static CustomerResponse toResponse(Customer customer) {
        return new CustomerResponse(customer.getId(), customer.getFullName(), customer.getEmail(), customer.getPhone());
    }
}
