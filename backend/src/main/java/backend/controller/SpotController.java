package backend.controller;

import backend.dto.SpotDtos.*;
import backend.entity.PlaceType;
import backend.entity.PurposeTag;
import backend.service.SpotService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import backend.dto.PageResponse;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/spots")
@RequiredArgsConstructor
public class SpotController {

    private final SpotService spotService;

    @GetMapping
    public PageResponse<SpotResponse> search(Authentication auth,
                                             @RequestParam(name = "minQuiet", required = false) Double minQuiet,
                                             @RequestParam(name = "category", required = false) PlaceType category,
                                             @RequestParam(name = "purpose", required = false) PurposeTag purpose,
                                             @RequestParam(name = "q", required = false) String q,
                                             @RequestParam(name = "lat", required = false) Double lat,
                                             @RequestParam(name = "lng", required = false) Double lng,
                                             @RequestParam(name = "radiusKm", required = false) Double radiusKm,
                                             @RequestParam(name = "page", defaultValue = "0") int page,
                                             @RequestParam(name = "size", defaultValue = "50") int size) {
        return spotService.search(auth.getName(), minQuiet, category, purpose, q, lat, lng, radiusKm, page, size);
    }

    @GetMapping("/{id}")
    public SpotResponse get(Authentication auth, @PathVariable("id") Long id) {
        return spotService.get(id, auth.getName());
    }

    @PostMapping
    @ResponseStatus(HttpStatus.CREATED)
    public SpotResponse create(Authentication auth, @Valid @RequestBody SpotRequest req) {
        return spotService.create(auth.getName(), req);
    }

    @PutMapping("/{id}")
    public SpotResponse update(Authentication auth, @PathVariable("id") Long id, @Valid @RequestBody SpotRequest req) {
        return spotService.update(id, auth.getName(), req);
    }

    @DeleteMapping("/{id}")
    public Map<String, String> delete(Authentication auth, @PathVariable("id") Long id) {
        spotService.delete(id, auth.getName());
        return Map.of("message", "Spot deleted");
    }
}