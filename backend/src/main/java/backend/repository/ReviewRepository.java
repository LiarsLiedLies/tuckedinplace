package backend.repository;

import backend.entity.Review;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;

import java.util.List;
import java.util.Optional;

public interface ReviewRepository extends JpaRepository<Review, Long> {
    List<Review> findBySpotId(Long spotId);
    List<Review> findBySpotIdOrderByCreatedAtDesc(Long spotId);
    Optional<Review> findBySpotIdAndUserId(Long spotId, Long userId);
    void deleteBySpotId(Long spotId);
    Page<Review> findBySpotId(Long spotId, Pageable pageable);

}