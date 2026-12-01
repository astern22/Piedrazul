package co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web;

import co.edu.unicauca.piedrazul.professionals.application.port.in.SpecialtyUseCase;
import co.edu.unicauca.piedrazul.professionals.domain.model.Specialty;
import co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto.SpecialtyRequest;
import co.edu.unicauca.piedrazul.professionals.infrastructure.adapter.in.web.dto.SpecialtyResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpStatus;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

@RestController
@RequestMapping("/api/specialties")
public class SpecialtyController {

    private final SpecialtyUseCase specialties;

    public SpecialtyController(SpecialtyUseCase specialties) {
        this.specialties = specialties;
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SpecialtyResponse create(@Valid @RequestBody SpecialtyRequest request) {
        return toResponse(specialties.create(request.name()));
    }

    @GetMapping
    public List<SpecialtyResponse> findAll() {
        return specialties.findAll().stream().map(SpecialtyController::toResponse).toList();
    }

    private static SpecialtyResponse toResponse(Specialty specialty) {
        return new SpecialtyResponse(specialty.getId(), specialty.getName());
    }
}
