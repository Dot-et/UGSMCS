package et.edu.dbu.ugsmcs.changerequest.repository;

import et.edu.dbu.ugsmcs.changerequest.entity.ChangeRequest;
import et.edu.dbu.ugsmcs.changerequest.entity.RequestStatus;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface ChangeRequestRepository extends JpaRepository<ChangeRequest, Long> {

    List<ChangeRequest> findByStatusOrderByRequestedAtDesc(RequestStatus status);

    List<ChangeRequest> findByRequestedByOrderByRequestedAtDesc(String requestedBy);
}
