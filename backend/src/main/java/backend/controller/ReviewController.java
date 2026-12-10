package backend.controller;

import backend.dto.ReviewDtos.*;
import backend.service.ReviewService;
import jakarta.validation.Valid;
import lombok.RequiredArgsConstructor;
import org.springframework.security.core.Authentication;
import org.springframework.web.bind.annotation.*;
import backend.dto.PageResponse;

import java.util.List;
import java.util.Map;

@RestController
@RequestMapping("/api/spots/{spotId}/reviews")
@RequiredArgsConstructor
public class ReviewController {

    private final ReviewService reviewService;

    @GetMapping
    public PageResponse<ReviewResponse> list(Authentication auth, @PathVariable("spotId") Long spotId,
                                             @RequestParam(name = "page", defaultValue = "0") int page,
                                             @RequestParam(name = "size", defaultValue = "10") int size) {
        return reviewService.list(spotId, auth.getName(), page, size);
    }

    @GetMapping("/mine")
    public ReviewResponse mine(Authentication auth, @PathVariable("spotId") Long spotId) {
        return reviewService.getMine(spotId, auth.getName());
    }

    @PutMapping
    public ReviewResponse upsert(Authentication auth, @PathVariable("spotId") Long spotId,
                                 @Valid @RequestBody ReviewRequest req) {
        return reviewService.upsert(spotId, auth.getName(), req);
    }

    @DeleteMapping("/mine")
    public Map<String, String> deleteMine(Authentication auth, @PathVariable("spotId") Long spotId) {
        reviewService.deleteMine(spotId, auth.getName());
        return Map.of("message", "Review deleted");
    }
}