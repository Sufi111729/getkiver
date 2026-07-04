package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ProviderClaimRequest;
import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.RequestStatus;
import com.sufi.getkiver.entity.ServiceProvider;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProviderClaimRequestRepository extends JpaRepository<ProviderClaimRequest, Long> {

	List<ProviderClaimRequest> findByStatus(RequestStatus status);

	List<ProviderClaimRequest> findByRequestedByUser(ProviderUser requestedByUser);

	boolean existsByProviderAndStatus(ServiceProvider provider, RequestStatus status);
}
