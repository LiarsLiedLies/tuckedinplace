package backend.dto;

import jakarta.validation.constraints.*;

import java.time.LocalDateTime;

public class ReviewDtos {

    public record ReviewRequest(
            @NotNull(message = "Quietness rating is required")
            @Min(value = 1, message = "Quietness rating must be between 1 and 5")
            @Max(value = 5, message = "Quietness rating must be between 1 and 5") Integer quietnessRating,
            @NotNull(message = "Comfort rating is required")
            @Min(value = 1, message = "Comfort rating must be between 1 and 5")
            @Max(value = 5, message = "Comfort rating must be between 1 and 5") Integer comfortRating,
            @Size(max = 1000, message = "Comment must be 1000 characters or less") String howItFelt
    ) {}

    public record ReviewResponse(Long id, Long spotId, String userName, int quietnessRating, int comfortRating,
                                 String howItFelt, LocalDateTime createdAt, boolean mine) {}
}