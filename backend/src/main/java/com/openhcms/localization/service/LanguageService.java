package com.openhcms.localization.service;

import com.openhcms.exception.BadRequestException;
import com.openhcms.localization.dto.LanguageResponse;
import com.openhcms.localization.entity.Language;
import com.openhcms.localization.repository.LanguageRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
public class LanguageService {

    private final LanguageRepository languageRepository;

    public LanguageService(LanguageRepository languageRepository) {
        this.languageRepository = languageRepository;
    }

    @Transactional(readOnly = true)
    public List<LanguageResponse> getActiveLanguages() {
        return languageRepository.findAllByActiveTrueOrderByDisplayOrderAsc()
                .stream()
                .map(lang -> new LanguageResponse(
                        lang.getCode(),
                        lang.getName(),
                        lang.getNativeName(),
                        lang.isRtl(),
                        lang.getDisplayOrder()
                ))
                .toList();
    }

    @Transactional(readOnly = true)
    public List<String> getActiveLanguageCodes() {
        return languageRepository.findAllByActiveTrueOrderByDisplayOrderAsc()
                .stream()
                .map(Language::getCode)
                .toList();
    }

    @Transactional(readOnly = true)
    public Language requireActiveLanguage(String code) {
        return languageRepository.findById(code)
                .filter(Language::isActive)
                .orElseThrow(() -> new BadRequestException("Unsupported or inactive language code: " + code));
    }
}
