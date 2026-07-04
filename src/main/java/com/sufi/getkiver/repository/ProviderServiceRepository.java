package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ProviderService;
import com.sufi.getkiver.entity.ServiceProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProviderServiceRepository extends JpaRepository<ProviderService, Long> {

	List<ProviderService> findByProvider(ServiceProvider provider);

	void deleteByProvider(ServiceProvider provider);
}
