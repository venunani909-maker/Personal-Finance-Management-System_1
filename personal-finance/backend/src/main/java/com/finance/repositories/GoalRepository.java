package com.finance.repositories;

import com.finance.models.Goal;
import com.finance.models.User;
import org.springframework.data.jpa.repository.JpaRepository;
import java.util.List;

public interface GoalRepository extends JpaRepository<Goal, Long> {
    List<Goal> findByUserOrderByIdDesc(User user);
}
