package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ServiceSubType;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ServiceSubTypeRepository extends JpaRepository<ServiceSubType, Long> {

	Optional<ServiceSubType> findByServiceTypeIdAndSlug(Long serviceTypeId, String slug);

	List<ServiceSubType> findByServiceTypeIdAndActiveTrueOrderByDisplayOrderAscNameAsc(Long serviceTypeId);

	List<ServiceSubType> findByServiceTypeIdOrderByDisplayOrderAscNameAsc(Long serviceTypeId);

	List<ServiceSubType> findByIdIn(List<Long> ids);
}
