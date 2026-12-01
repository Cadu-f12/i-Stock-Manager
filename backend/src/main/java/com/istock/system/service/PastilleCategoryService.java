package com.istock.system.service;

import com.istock.system.dtos.request.PastilleCategoryRequest;
import com.istock.system.dtos.response.CategoryView;
import com.istock.system.dtos.response.PastilleCategoryListDTO;
import com.istock.system.entities.PastilleCategory;
import com.istock.system.exception.PastilleCategoryAlreadyExists;
import com.istock.system.exception.PastilleCategoryInUse;
import com.istock.system.exception.PastilleCategoryNotFound;
import com.istock.system.repository.PastilleCategoryRepository;
import com.istock.system.repository.PastilleRepository;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.List;
import java.util.Objects;

@Service
public class PastilleCategoryService {
    private final PastilleCategoryRepository categories;
    private final PastilleRepository pastilles;

    public PastilleCategoryService(PastilleCategoryRepository categories, PastilleRepository pastilles) {
        this.categories = categories;
        this.pastilles = pastilles;
    }

    @Transactional(readOnly = true)
    public List<PastilleCategoryListDTO> list() {
        return categories.listWithUsage().stream()
                .map(row -> new PastilleCategoryListDTO(row.getId(), row.getName(), row.getPastilleCount()))
                .toList();
    }

    @Transactional
    public CategoryView create(PastilleCategoryRequest request) {
        return save(new PastilleCategory(), request.name());
    }

    @Transactional
    public CategoryView rename(Long id, PastilleCategoryRequest request) {
        PastilleCategory category = categories.findById(id).orElseThrow(PastilleCategoryNotFound::new);
        return save(category, request.name());
    }

    @Transactional
    public CategoryView delete(Long id) {
        PastilleCategory category = categories.findForDeletion(id).orElseThrow(PastilleCategoryNotFound::new);
        if (pastilles.existsByCategoryId(id)) {
            throw new PastilleCategoryInUse();
        }
        CategoryView response = view(category);
        categories.delete(category);
        return response;
    }

    private CategoryView save(PastilleCategory category, String name) {
        PastilleCategory candidate = new PastilleCategory();
        candidate.rename(name);
        String key = candidate.getNormalizedName();
        if (key.equals("sem categoria") || categories.findByNormalizedName(key)
                .filter(other -> !Objects.equals(other.getId(), category.getId())).isPresent()) {
            throw new PastilleCategoryAlreadyExists();
        }
        category.rename(name);
        return view(categories.saveAndFlush(category));
    }

    private CategoryView view(PastilleCategory category) {
        return new CategoryView(category.getId(), category.getName());
    }
}
