package com.RentFlow.repository;

import java.util.List;
import java.util.Optional;

import org.springframework.data.jpa.repository.JpaRepository;

import com.RentFlow.entity.Organization;
import com.RentFlow.enums.OrganizationStatus;

public interface OrganizationRepository
        extends JpaRepository<Organization, Long> {

    Optional<Organization> findBySlug(String slug);

    boolean existsBySlug(String slug);

    List<Organization> findByStatus(
            OrganizationStatus status);

    List<Organization> findAllByOrderByIdDesc();

    long countByStatus(
            OrganizationStatus status);
}