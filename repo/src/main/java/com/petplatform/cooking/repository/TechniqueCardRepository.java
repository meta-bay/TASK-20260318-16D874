package com.petplatform.cooking.repository;

import com.petplatform.cooking.domain.TechniqueCard;
import java.util.List;
import org.springframework.data.jpa.repository.JpaRepository;

public interface TechniqueCardRepository extends JpaRepository<TechniqueCard, Long> {
    List<TechniqueCard> findByTagsContainingIgnoreCase(String tag);
}
