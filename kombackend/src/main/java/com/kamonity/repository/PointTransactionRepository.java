package com.kamonity.repository;
import com.kamonity.model.PointTransaction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import java.util.List;
public interface PointTransactionRepository extends JpaRepository<PointTransaction,Long> {
 @Query("select pt.recipient.id, sum(pt.points) from PointTransaction pt group by pt.recipient.id")
 List<Object[]> sumPointsByRecipient();
}
