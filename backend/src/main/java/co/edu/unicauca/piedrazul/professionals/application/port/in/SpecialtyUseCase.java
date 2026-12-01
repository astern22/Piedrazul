package co.edu.unicauca.piedrazul.professionals.application.port.in;

import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;

import java.util.List;

public interface SpecialtyUseCase {

    Specialty create(String name);

    List<Specialty> findAll();
}
