package com.example.demo.service;

import com.example.demo.common.Errors;
import com.example.demo.dto.skill.CreateSkillRequest;
import com.example.demo.dto.skill.SkillResponse;
import com.example.demo.entity.Skill;
import com.example.demo.mapper.Mapper;
import com.example.demo.repository.SkillRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;

@Service
@RequiredArgsConstructor
public class SkillService {

    private final SkillRepository skillRepository;

    @Transactional(readOnly = true)
    public List<SkillResponse> getSkills() {
        return skillRepository.findAll().stream().map(Mapper::skill).toList();
    }

    @Transactional
    public SkillResponse create(CreateSkillRequest request) {
        String name = request.name().trim();
        if (skillRepository.existsByNameIgnoreCase(name)) {
            throw Errors.conflict("Такой навык уже есть");
        }
        Skill skill = new Skill();
        skill.setName(name);
        return Mapper.skill(skillRepository.save(skill));
    }

    @Transactional
    public void delete(Long id) {
        if (!skillRepository.existsById(id)) {
            throw Errors.notFound("Навык не найден");
        }
        skillRepository.deleteById(id);
    }
}