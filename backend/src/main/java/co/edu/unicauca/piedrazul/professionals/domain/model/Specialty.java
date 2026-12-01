package co.edu.unicauca.piedrazul.professionals.domain.model;

import co.edu.unicauca.piedrazul.common.domain.exception.BusinessRuleException;

/** Especialidad medica o terapeutica. */
public class Specialty {

    public static final int MAX_NAME_LENGTH = 100;

    private final Long id;
    private final String name;

    public Specialty(Long id, String name) {
        this.id = id;
        this.name = name;
    }

    public static Specialty create(String name) {
        String value = name == null ? "" : name.trim();
        if (value.isEmpty()) {
            throw new BusinessRuleException("El nombre de la especialidad es obligatorio");
        }
        if (value.length() > MAX_NAME_LENGTH) {
            throw new BusinessRuleException("El nombre de la especialidad no debe exceder 100 caracteres");
        }
        return new Specialty(null, value);
    }

    public Long getId() {
        return id;
    }

    public String getName() {
        return name;
    }
}
