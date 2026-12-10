package backend.dto;

import backend.entity.PlaceType;
import backend.entity.PurposeTag;
import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public class SpotDtos {

    public record SpotRequest(
            @NotBlank(message = "Title is required")
            @Size(max = 150, message = "Title must be 150 characters or less") String title,
            @Size(max = 1000, message = "Description must be 1000 characters or less") String description,
            @NotNull(message = "Latitude is required")
            @DecimalMin(value = "-90", message = "Latitude must be between -90 and 90")
            @DecimalMax(value = "90", message = "Latitude must be between -90 and 90") Double latitude,
            @NotNull(message = "Longitude is required")
            @DecimalMin(value = "-180", message = "Longitude must be between -180 and 180")
            @DecimalMax(value = "180", message = "Longitude must be between -180 and 180") Double longitude,
            @NotNull(message = "Place type is required") PlaceType category,
            @NotNull(message = "Purpose is required") PurposeTag purpose
    ) {}

    public record SpotResponse(Long id, String title, String description, String address,
                               double latitude, double longitude, PlaceType category, PurposeTag purpose,
                               double avgQuiet, double avgComfort, int reviewCount, Long createdById,
                               String createdByName, LocalDateTime createdAt, Double distanceKm, boolean mine) {}
}