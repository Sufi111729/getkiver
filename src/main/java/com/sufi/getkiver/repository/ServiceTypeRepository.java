package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ServiceType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceTypeRepository extends JpaRepository<ServiceType, Long> {

	Optional<ServiceType> findBySlug(String slug);

	List<ServiceType> findByActiveTrueOrderByDisplayOrderAscNameAsc();
}
