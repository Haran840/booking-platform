package com.booking.repository;

import com.booking.model.Theatre;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

@Repository
public interface TheatreRepository extends JpaRepository<Theatre, Long> {

    List<Theatre> findByCityAndStatus(String city, Theatre.TheatreStatus status);

    List<Theatre> findByPartnerId(Long partnerId);
}
