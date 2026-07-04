package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ProviderPhoto;
import com.sufi.getkiver.entity.ServiceProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProviderPhotoRepository extends JpaRepository<ProviderPhoto, Long> {

	List<ProviderPhoto> findByProvider(ServiceProvider provider);
}
