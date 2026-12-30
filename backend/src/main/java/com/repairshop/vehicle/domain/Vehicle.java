package com.repairshop.vehicle.domain;

import com.repairshop.customer.domain.Customer;
import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.ManyToOne;
import jakarta.persistence.Table;

@Entity
@Table(name = "vehicles")
public class Vehicle {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @ManyToOne(fetch = FetchType.LAZY, optional = false)
    @JoinColumn(name = "customer_id", nullable = false)
    private Customer customer;

    @Column(length = 17)
    private String vin;

    @Column(name = "license_plate", nullable = false, length = 20)
    private String licensePlate;

    @Column(name = "plate_region", nullable = false, length = 80)
    private String plateRegion;

    @Column(nullable = false, length = 100)
    private String make;

    @Column(nullable = false, length = 100)
    private String model;

    @Column(name = "model_year")
    private Integer modelYear;

    protected Vehicle() {
    }

    public Vehicle(
            Customer customer,
            String vin,
            String licensePlate,
            String plateRegion,
            String make,
            String model,
            Integer modelYear) {
        this.customer = customer;
        this.vin = vin;
        this.licensePlate = licensePlate;
        this.plateRegion = plateRegion;
        this.make = make;
        this.model = model;
        this.modelYear = modelYear;
    }

    public Long getId() {
        return id;
    }

    public Customer getCustomer() {
        return customer;
    }

    public String getVin() {
        return vin;
    }

    public String getLicensePlate() {
        return licensePlate;
    }

    public String getPlateRegion() {
        return plateRegion;
    }

    public String getMake() {
        return make;
    }

    public String getModel() {
        return model;
    }

    public Integer getModelYear() {
        return modelYear;
    }

    public void update(
            Customer customer,
            String vin,
            String licensePlate,
            String plateRegion,
            String make,
            String model,
            Integer modelYear) {
        this.customer = customer;
        this.vin = vin;
        this.licensePlate = licensePlate;
        this.plateRegion = plateRegion;
        this.make = make;
        this.model = model;
        this.modelYear = modelYear;
    }
}
