package com.sufi.getkiver.repository;

import com.sufi.getkiver.entity.ServiceProvider;
import com.sufi.getkiver.entity.VerificationStatus;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

import java.util.List;
import java.util.Optional;

public interface ServiceProviderRepository extends JpaRepository<ServiceProvider, Long> {

	Optional<ServiceProvider> findByOsmIdAndOsmType(Long osmId, String osmType);

	List<ServiceProvider> findByServiceType(String serviceType);

	List<ServiceProvider> findByServiceTypeAndLatitudeAndLongitude(String serviceType, Double latitude, Double longitude);

	Optional<ServiceProvider> findByPrimaryPhone(String primaryPhone);

	Optional<ServiceProvider> findByWhatsappNumber(String whatsappNumber);

	List<ServiceProvider> findByVerificationStatus(VerificationStatus verificationStatus);

	@Query("""
			select p from ServiceProvider p
			where p.active = true
			and p.serviceType = :serviceType
			and (p.source = com.sufi.getkiver.entity.ProviderSource.OPENSTREETMAP
				or p.source = com.sufi.getkiver.entity.ProviderSource.OSM
				or p.verificationStatus = com.sufi.getkiver.entity.VerificationStatus.VERIFIED)
			and p.verificationStatus <> com.sufi.getkiver.entity.VerificationStatus.REJECTED
			and p.verificationStatus <> com.sufi.getkiver.entity.VerificationStatus.SUSPENDED
			""")
	List<ServiceProvider> findPublicSearchCandidates(@Param("serviceType") String serviceType);

	@Query("""
			select p from ServiceProvider p
			where lower(p.businessName) like lower(concat('%', :query, '%'))
			or p.primaryPhone = :query
			or p.serviceType = :query
			or lower(p.address) like lower(concat('%', :query, '%'))
			""")
	List<ServiceProvider> searchExisting(@Param("query") String query);
}
