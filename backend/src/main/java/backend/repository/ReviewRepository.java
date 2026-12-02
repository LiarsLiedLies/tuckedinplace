package backend.repository;

import backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findBySpotId(Long spotId);
    List<Review> findBySpotIdOrderByCreatedAtDesc(Long spotId);
    Optional<Review> findBySpotIdAndUserId(Long spotId, Long userId);
    void deleteBySpotId(Long spotId);
}