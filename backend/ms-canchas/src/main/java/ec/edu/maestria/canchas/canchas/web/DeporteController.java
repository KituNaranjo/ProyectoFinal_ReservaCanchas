package ec.edu.maestria.canchas.canchas.web;

import ec.edu.maestria.canchas.canchas.dto.DeporteResponse;
import ec.edu.maestria.canchas.canchas.service.CanchaService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.tags.Tag;
import java.util.List;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/deportes")
@Tag(name = "Deportes", description = "Catalogo de deportes soportados")
public class DeporteController {

    private final CanchaService canchaService;

    public DeporteController(CanchaService canchaService) {
        this.canchaService = canchaService;
    }

    @GetMapping
    @Operation(summary = "Listar los deportes disponibles")
    public List<DeporteResponse> listar() {
        return canchaService.listarDeportes();
    }
}
