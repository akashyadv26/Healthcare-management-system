package com.openhcms.localization.repository;

import com.openhcms.localization.entity.Language;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;

public interface LanguageRepository extends JpaRepository<Language, String> {
    List<Language> findAllByActiveTrueOrderByDisplayOrderAsc();
}
