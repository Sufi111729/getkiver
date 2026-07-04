package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ProviderUpdateRequest;
import com.sufi.getkiver.entity.ProviderUser;
import com.sufi.getkiver.entity.RequestStatus;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface ProviderUpdateRequestRepository extends JpaRepository<ProviderUpdateRequest, Long> {

	List<ProviderUpdateRequest> findByStatus(RequestStatus status);

	List<ProviderUpdateRequest> findByRequestedByUser(ProviderUser requestedByUser);
}
