package com.librario.controller;

import com.librario.entity.Category;
import com.librario.repository.CategoryRepository;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/categories")
@CrossOrigin
public class CategoryController {

    @Autowired private CategoryRepository categoryRepo;

    @GetMapping
    public List<Category> getAll() { return categoryRepo.findAll(); }

    @PostMapping
    public ResponseEntity<?> add(@RequestBody Map<String, String> body) {
        try {
            if (categoryRepo.existsByName(body.get("name")))
                return ResponseEntity.badRequest().body(Map.of("error", "Category already exists"));
            Category category = new Category();
            category.setName(body.get("name"));
            category.setDescription(body.get("description"));
            return ResponseEntity.ok(categoryRepo.save(category));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(Map.of("error", e.getMessage()));
        }
    }

    @DeleteMapping("/{id}")
    public ResponseEntity<?> delete(@PathVariable Long id) {
        categoryRepo.deleteById(id);
        return ResponseEntity.ok(Map.of("message", "Category deleted"));
    }
}