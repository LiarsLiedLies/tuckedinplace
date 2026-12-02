package backend.service;

import backend.dto.ReviewDtos.*;
import backend.entity.Review;
import backend.entity.Spot;
import backend.entity.User;
import backend.repository.ReviewRepository;
import backend.repository.SpotRepository;
import backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.List;

@Service
@RequiredArgsConstructor
public class ReviewService {

    private final ReviewRepository reviewRepository;
    private final SpotRepository spotRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<ReviewResponse> list(Long spotId, String email) {
        findSpot(spotId);
        return reviewRepository.findBySpotIdOrderByCreatedAtDesc(spotId).stream()
                .map(r -> toResponse(r, email)).toList();
    }

    @Transactional
    public ReviewResponse upsert(Long spotId, String email, ReviewRequest req) {
        Spot spot = findSpot(spotId);
        User user = findUser(email);
        if (spot.getCreatedBy().getId().equals(user.getId())) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You cannot rate your own spot");
        }
        Review review = reviewRepository.findBySpotIdAndUserId(spotId, user.getId()).orElseGet(() -> {
            Review r = new Review();
            r.setSpot(spot);
            r.setUser(user);
            return r;
        });
        review.setQuietnessRating(req.quietnessRating());
        review.setComfortRating(req.comfortRating());
        review.setHowItFelt(req.howItFelt() == null || req.howItFelt().isBlank() ? null : req.howItFelt().trim());
        reviewRepository.save(review);
        recalculate(spot);
        return toResponse(review, email);
    }

    @Transactional
    public void deleteMine(Long spotId, String email) {
        Spot spot = findSpot(spotId);
        User user = findUser(email);
        Review review = reviewRepository.findBySpotIdAndUserId(spotId, user.getId())
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "You have not reviewed this spot"));
        reviewRepository.delete(review);
        recalculate(spot);
    }

    private void recalculate(Spot spot) {
        List<Review> all = reviewRepository.findBySpotId(spot.getId());
        spot.setReviewCount(all.size());
        spot.setAvgQuiet(round1(all.stream().mapToInt(Review::getQuietnessRating).average().orElse(0)));
        spot.setAvgComfort(round1(all.stream().mapToInt(Review::getComfortRating).average().orElse(0)));
        spotRepository.save(spot);
    }

    private double round1(double v) {
        return Math.round(v * 10.0) / 10.0;
    }

    private Spot findSpot(Long id) {
        return spotRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Spot not found"));
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private ReviewResponse toResponse(Review r, String email) {
        return new ReviewResponse(r.getId(), r.getSpot().getId(), r.getUser().getName(), r.getQuietnessRating(),
                r.getComfortRating(), r.getHowItFelt(), r.getCreatedAt(), r.getUser().getEmail().equals(email));
    }
}