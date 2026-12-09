package com.tapup.user_bff.service;

import com.tapup.user_bff.model.SocietyFlats;
import com.tapup.user_bff.repository.SocietyFlatsRepository;
import com.tapup.user_bff.repository.custom.CustomRepository;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.domain.Specification;
import org.springframework.stereotype.Service;

import java.util.Map;

@Slf4j
@Service
public class SocietyFlatsService extends CustomRepository<SocietyFlats> {

    private final SocietyFlatsRepository societyFlatsRepository;

    @Autowired
    public SocietyFlatsService(SocietyFlatsRepository societyFlatsRepository) {
        this.societyFlatsRepository = societyFlatsRepository;
    }

    public Page<SocietyFlats> findSocietyFlatsByDynamicFilter(
            Map<String, Object> params,
            Pageable pageable) {
        Specification<SocietyFlats> spec = dynamicFilter(params, SocietyFlats.class);
        return societyFlatsRepository.findAll(spec, pageable);
    }



}
