package com.sai.ganesh.repository;

import com.sai.ganesh.model.ShortLink;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.Optional;

public interface ShortLinkRepository extends JpaRepository<ShortLink, Long> {
    boolean existsByShortCode(String shortCode);
    Optional<ShortLink> findByShortCode(String shortCode);
}