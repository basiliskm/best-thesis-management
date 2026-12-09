package gr.aueb.cf.galaxis.repository;

import gr.aueb.cf.galaxis.model.User;
import gr.aueb.cf.galaxis.model.UserLog;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface UserLogRepository extends JpaRepository<UserLog, Long> {

    List<UserLog> findAllByUserOrderByLogDateAsc(User user);
}
