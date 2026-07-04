package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ProviderRegistrationRequest;
import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProviderRegistrationRequestRepository extends JpaRepository<ProviderRegistrationRequest, Long> {

	List<ProviderRegistrationRequest> findByStatus(RequestStatus status);

	List<ProviderRegistrationRequest> findByRequestedByUser(ProviderUser requestedByUser);
}
