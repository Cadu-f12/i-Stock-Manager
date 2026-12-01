package com.istock.system.controller;

import com.istock.system.dtos.request.PastilleCategoryRequest;
import com.istock.system.dtos.response.CategoryView;
import com.istock.system.dtos.response.ApiError;
import com.istock.system.dtos.response.PastilleCategoryListDTO;
import com.istock.system.service.PastilleCategoryService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.media.Content;
import io.swagger.v3.oas.annotations.media.Schema;
import io.swagger.v3.oas.annotations.responses.ApiResponse;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/pastilles/categories")
@Tag(name = "Pastille Categories", description = "Categories used to organize pastilles")
public class PastilleCategoryController {
    private final PastilleCategoryService categoryService;

    public PastilleCategoryController(PastilleCategoryService categoryService) {
        this.categoryService = categoryService;
    }

    @GetMapping
    @Operation(summary = "List pastille categories", description = "Returns all categories with the number of linked pastilles, including categories with no links.")
    @ApiResponse(responseCode = "200", description = "Categories returned")
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public List<PastilleCategoryListDTO> list() {
        return categoryService.list();
    }

    @PostMapping
    @Operation(summary = "Create a pastille category", description = "Category names must be unique after normalization; Sem categoria is reserved.")
    @ApiResponse(responseCode = "201", description = "Category created")
    @ApiResponse(responseCode = "400", description = "Invalid request", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Category name already exists or is reserved", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ResponseStatus(HttpStatus.CREATED)
    public CategoryView create(@Valid @RequestBody PastilleCategoryRequest body) {
        return categoryService.create(body);
    }

    @PutMapping("/{id}")
    @Operation(summary = "Rename a pastille category", description = "Category names must be unique after normalization; Sem categoria is reserved.")
    @ApiResponse(responseCode = "200", description = "Category updated")
    @ApiResponse(responseCode = "400", description = "Invalid request or category ID", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Category name already exists or is reserved", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public CategoryView rename(@Parameter(description = "Pastille category ID", example = "1") @PathVariable Long id, @Valid @RequestBody PastilleCategoryRequest body) {
        return categoryService.rename(id, body);
    }

    @DeleteMapping("/{id}")
    @Operation(summary = "Delete a pastille category", description = "Only categories without linked pastilles can be deleted.")
    @ApiResponse(responseCode = "200", description = "Category deleted")
    @ApiResponse(responseCode = "400", description = "Invalid category ID", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "401", description = "Authentication required", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "404", description = "Category not found", content = @Content(schema = @Schema(implementation = ApiError.class)))
    @ApiResponse(responseCode = "409", description = "Category has linked pastilles", content = @Content(schema = @Schema(implementation = ApiError.class)))
    public CategoryView delete(@Parameter(description = "Pastille category ID", example = "1") @PathVariable Long id) {
        return categoryService.delete(id);
    }
}
