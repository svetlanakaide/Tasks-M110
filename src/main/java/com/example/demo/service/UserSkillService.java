package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.skill.UserSkillRequest;
import com.example.demo.dto.skill.UserSkillResponse;
import com.example.demo.entity.UserSkill;
import com.example.demo.entity.UserSkillId;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.SkillRepository;
import com.example.demo.repository.UserRepository;
import com.example.demo.repository.UserSkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

@Service
@RequiredArgsConstructor
public class UserSkillService {

    private final UserSkillRepository userSkillRepository;
    private final SkillRepository skillRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<UserSkillResponse> getUserSkills(Long userId) {
        if (!userRepository.existsById(userId)) {
            throw Errors.notFound("Пользователь не найден");
        }
        return userSkillRepository.findAllByUser_Id(userId).stream().map(Mapper::userSkill).toList();
    }

    @Transactional
    public List<UserSkillResponse> updateUserSkills(Long userId, List<UserSkillRequest> requests) {
        Set<Long> requested = new HashSet<>();
        for (UserSkillRequest r : requests) {
            if (r.skillId() == null || r.level() == null || r.level() < 1 || r.level() > 5) {
                throw Errors.badRequest("Для каждого навыка нужны skillId и уровень от 1 до 5");
            }
            if (!requested.add(r.skillId())) {
                throw Errors.badRequest("Навык " + r.skillId() + " указан дважды");
            }
            if (!skillRepository.existsById(r.skillId())) {
                throw Errors.notFound("Навык " + r.skillId() + " не найден");
            }
        }

        Map<Long, UserSkill> existing = new HashMap<>();
        for (UserSkill us : userSkillRepository.findAllByUser_Id(userId)) {
            if (requested.contains(us.getId().getSkillId())) {
                existing.put(us.getId().getSkillId(), us);
            } else {
                userSkillRepository.delete(us);
            }
        }
        for (UserSkillRequest r : requests) {
            UserSkill us = existing.get(r.skillId());
            if (us == null) {
                us = new UserSkill();
                us.setId(new UserSkillId(userId, r.skillId()));
                us.setUser(userRepository.getReferenceById(userId));
                us.setSkill(skillRepository.getReferenceById(r.skillId()));
            }
            us.setLevel(r.level());
            userSkillRepository.save(us);
        }
        userSkillRepository.flush();
        return userSkillRepository.findAllByUser_Id(userId).stream().map(Mapper::userSkill).toList();
    }
}