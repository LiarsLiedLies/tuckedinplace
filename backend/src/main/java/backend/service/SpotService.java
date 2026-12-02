package backend.service;

import backend.dto.SpotDtos.*;
import backend.entity.*;
import backend.repository.ReviewRepository;
import backend.repository.SpotRepository;
import backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

import java.util.Comparator;
import java.util.List;

@Service
@RequiredArgsConstructor
public class SpotService {

    private final SpotRepository spotRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;

    @Transactional(readOnly = true)
    public List<SpotResponse> search(String email, Double minQuiet, PlaceType category, PurposeTag purpose,
                                     String q, Double lat, Double lng, Double radiusKm) {
        String needle = (q == null || q.isBlank()) ? null : q.trim().toLowerCase();
        List<SpotResponse> result = spotRepository.findAll(Sort.by(Sort.Direction.DESC, "createdAt")).stream()
                .filter(s -> minQuiet == null || s.getAvgQuiet() >= minQuiet)
                .filter(s -> category == null || s.getCategory() == category)
                .filter(s -> purpose == null || s.getPurpose() == purpose)
                .filter(s -> needle == null
                        || s.getTitle().toLowerCase().contains(needle)
                        || (s.getDescription() != null && s.getDescription().toLowerCase().contains(needle)))
                .map(s -> toResponse(s, email, lat, lng))
                .filter(r -> radiusKm == null || r.distanceKm() == null || r.distanceKm() <= radiusKm)
                .toList();
        if (lat != null && lng != null) {
            result = result.stream().sorted(Comparator.comparingDouble(SpotResponse::distanceKm)).toList();
        }
        return result;
    }

    @Transactional(readOnly = true)
    public SpotResponse get(Long id, String email) {
        return toResponse(findSpot(id), email, null, null);
    }

    @Transactional
    public SpotResponse create(String email, SpotRequest req) {
        Spot spot = new Spot();
        spot.setCreatedBy(findUser(email));
        apply(spot, req);
        return toResponse(spotRepository.save(spot), email, null, null);
    }

    @Transactional
    public SpotResponse update(Long id, String email, SpotRequest req) {
        Spot spot = findSpot(id);
        if (!isOwner(spot, email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only edit your own spots");
        }
        apply(spot, req);
        return toResponse(spotRepository.save(spot), email, null, null);
    }

    @Transactional
    public void delete(Long id, String email) {
        Spot spot = findSpot(id);
        boolean admin = findUser(email).getRole() == Role.ADMIN;
        if (!admin && !isOwner(spot, email)) {
            throw new ResponseStatusException(HttpStatus.FORBIDDEN, "You can only delete your own spots");
        }
        reviewRepository.deleteBySpotId(id);
        spotRepository.delete(spot);
    }

    private void apply(Spot spot, SpotRequest req) {
        spot.setTitle(req.title().trim());
        spot.setDescription(req.description() == null || req.description().isBlank() ? null : req.description().trim());
        spot.setLatitude(req.latitude());
        spot.setLongitude(req.longitude());
        spot.setCategory(req.category());
        spot.setPurpose(req.purpose());
    }

    private Spot findSpot(Long id) {
        return spotRepository.findById(id)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Spot not found"));
    }

    private User findUser(String email) {
        return userRepository.findByEmail(email)
                .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "User not found"));
    }

    private boolean isOwner(Spot spot, String email) {
        return spot.getCreatedBy().getEmail().equals(email);
    }

    private SpotResponse toResponse(Spot s, String email, Double lat, Double lng) {
        Double distance = (lat == null || lng == null) ? null : haversineKm(lat, lng, s.getLatitude(), s.getLongitude());
        return new SpotResponse(s.getId(), s.getTitle(), s.getDescription(), s.getLatitude(), s.getLongitude(),
                s.getCategory(), s.getPurpose(), s.getAvgQuiet(), s.getAvgComfort(), s.getReviewCount(),
                s.getCreatedBy().getId(), s.getCreatedBy().getName(), s.getCreatedAt(), distance, isOwner(s, email));
    }

    private static double haversineKm(double lat1, double lon1, double lat2, double lon2) {
        double dLat = Math.toRadians(lat2 - lat1);
        double dLon = Math.toRadians(lon2 - lon1);
        double a = Math.sin(dLat / 2) * Math.sin(dLat / 2)
                + Math.cos(Math.toRadians(lat1)) * Math.cos(Math.toRadians(lat2)) * Math.sin(dLon / 2) * Math.sin(dLon / 2);
        return Math.round(6371.0 * 2 * Math.atan2(Math.sqrt(a), Math.sqrt(1 - a)) * 10.0) / 10.0;
    }
}