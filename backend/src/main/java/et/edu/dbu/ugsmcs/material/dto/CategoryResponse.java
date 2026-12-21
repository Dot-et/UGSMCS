package et.edu.dbu.ugsmcs.material.dto;

import et.edu.dbu.ugsmcs.material.entity.MaterialCategory;

public record CategoryResponse(Long id, String name, String description, boolean active) {

    public static CategoryResponse from(MaterialCategory c) {
        return new CategoryResponse(c.getId(), c.getName(), c.getDescription(), c.isActive());
    }
}