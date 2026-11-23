package com.kamonity.repository;

import com.kamonity.model.AdvertClick;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

public interface AdvertClickRepository extends JpaRepository<AdvertClick,Long> {
    @Query("select count(c) from AdvertClick c where c.advert.id=:advertId") long countForAdvert(@Param("advertId")Long advertId);
}
