package et.edu.dbu.ugsmcs.person.dto;

import et.edu.dbu.ugsmcs.person.entity.ResponsibleEntity;

public record EntityResponse(Long id, String name, String description, boolean active) {

    public static EntityResponse from(ResponsibleEntity e) {
        return new EntityResponse(e.getId(), e.getName(), e.getDescription(), e.isActive());
    }
}