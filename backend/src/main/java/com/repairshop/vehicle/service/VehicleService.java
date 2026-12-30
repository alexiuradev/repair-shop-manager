package com.repairshop.vehicle.service;

import com.repairshop.common.service.ConflictException;
import com.repairshop.common.service.ResourceNotFoundException;
import com.repairshop.customer.domain.Customer;
import com.repairshop.customer.repository.CustomerRepository;
import com.repairshop.vehicle.api.VehicleRequest;
import com.repairshop.vehicle.api.VehicleResponse;
import com.repairshop.vehicle.domain.Vehicle;
import com.repairshop.vehicle.repository.VehicleRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Locale;

@Service
@Transactional
public class VehicleService {

    private final VehicleRepository vehicleRepository;
    private final CustomerRepository customerRepository;

    public VehicleService(VehicleRepository vehicleRepository, CustomerRepository customerRepository) {
        this.vehicleRepository = vehicleRepository;
        this.customerRepository = customerRepository;
    }

    public VehicleResponse create(VehicleRequest request) {
        Customer customer = findCustomer(request.customerId());
        String vin = normalizeVin(request.vin());
        String licensePlate = normalizeRequired(request.licensePlate()).toUpperCase(Locale.ROOT);
        String plateRegion = normalizeRequired(request.plateRegion()).toUpperCase(Locale.ROOT);
        ensureUnique(vin, licensePlate, plateRegion, null);

        Vehicle vehicle = new Vehicle(
                customer,
                vin,
                licensePlate,
                plateRegion,
                normalizeRequired(request.make()),
                normalizeRequired(request.model()),
                request.modelYear());
        return toResponse(vehicleRepository.save(vehicle));
    }

    @Transactional(readOnly = true)
    public Page<VehicleResponse> search(String search, Long customerId, Pageable pageable) {
        if (customerId != null && !customerRepository.existsById(customerId)) {
            throw new ResourceNotFoundException("Customer " + customerId + " was not found.");
        }
        return vehicleRepository.search(normalizeSearch(search), customerId, pageable)
                .map(VehicleService::toResponse);
    }

    @Transactional(readOnly = true)
    public VehicleResponse get(Long id) {
        return toResponse(findVehicle(id));
    }

    public VehicleResponse update(Long id, VehicleRequest request) {
        Vehicle vehicle = findVehicle(id);
        Customer customer = findCustomer(request.customerId());
        String vin = normalizeVin(request.vin());
        String licensePlate = normalizeRequired(request.licensePlate()).toUpperCase(Locale.ROOT);
        String plateRegion = normalizeRequired(request.plateRegion()).toUpperCase(Locale.ROOT);
        ensureUnique(vin, licensePlate, plateRegion, id);

        vehicle.update(
                customer,
                vin,
                licensePlate,
                plateRegion,
                normalizeRequired(request.make()),
                normalizeRequired(request.model()),
                request.modelYear());
        return toResponse(vehicleRepository.save(vehicle));
    }

    public void delete(Long id) {
        vehicleRepository.delete(findVehicle(id));
    }

    private Vehicle findVehicle(Long id) {
        return vehicleRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Vehicle " + id + " was not found."));
    }

    private Customer findCustomer(Long id) {
        if (id == null) {
            throw new ResourceNotFoundException("A vehicle must be linked to an existing customer.");
        }
        return customerRepository.findById(id)
                .orElseThrow(() -> new ResourceNotFoundException("Customer " + id + " was not found."));
    }

    private void ensureUnique(String vin, String licensePlate, String plateRegion, Long currentId) {
        boolean duplicateVin = vin != null && (currentId == null
                ? vehicleRepository.existsByVinIgnoreCase(vin)
                : vehicleRepository.existsByVinIgnoreCaseAndIdNot(vin, currentId));
        if (duplicateVin) {
            throw new ConflictException("A vehicle with that VIN already exists.");
        }

        boolean duplicatePlate = currentId == null
                ? vehicleRepository.existsByLicensePlateIgnoreCaseAndPlateRegionIgnoreCase(
                        licensePlate, plateRegion)
                : vehicleRepository.existsByLicensePlateIgnoreCaseAndPlateRegionIgnoreCaseAndIdNot(
                        licensePlate, plateRegion, currentId);
        if (duplicatePlate) {
            throw new ConflictException("A vehicle with that license plate and region already exists.");
        }
    }

    private static String normalizeVin(String vin) {
        String normalized = normalizeOptional(vin);
        return normalized == null ? null : normalized.toUpperCase(Locale.ROOT);
    }

    private static String normalizeOptional(String value) {
        return value == null || value.isBlank() ? null : value.trim();
    }

    private static String normalizeRequired(String value) {
        return value.trim();
    }

    private static String normalizeSearch(String search) {
        return search == null || search.isBlank() ? null : search.trim();
    }

    private static VehicleResponse toResponse(Vehicle vehicle) {
        return new VehicleResponse(
                vehicle.getId(),
                vehicle.getCustomer().getId(),
                vehicle.getCustomer().getFullName(),
                vehicle.getVin(),
                vehicle.getLicensePlate(),
                vehicle.getPlateRegion(),
                vehicle.getMake(),
                vehicle.getModel(),
                vehicle.getModelYear());
    }
}
