package backend.service;

import backend.dto.PageResponse;
import backend.dto.SpotDtos.*;
import backend.entity.*;
import backend.repository.ReviewRepository;
import backend.repository.SpotRepository;
import backend.repository.SpotSpecs;
import backend.repository.UserRepository;
import lombok.RequiredArgsConstructor;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

@Service
@RequiredArgsConstructor
public class SpotService {

    private final SpotRepository spotRepository;
    private final ReviewRepository reviewRepository;
    private final UserRepository userRepository;
    private final GeocodingService geocodingService;

    @Transactional(readOnly = true)
    public PageResponse<SpotResponse> search(String email, Double minQuiet, PlaceType category, PurposeTag purpose,
                                             String q, Double lat, Double lng, Double radiusKm, int page, int size) {
        if ((lat != null && (lat < -90 || lat > 90)) || (lng != null && (lng < -180 || lng > 180))) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "Latitude or longitude is out of range");
        }
        if (minQuiet != null && (minQuiet < 1 || minQuiet > 5)) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "minQuiet must be between 1 and 5");
        }
        boolean near = lat != null && lng != null;
        Double radius = (near && radiusKm != null) ? Math.min(Math.max(radiusKm, 0.1), 200.0) : null;
        int safeSize = Math.min(Math.max(size, 1), 100);
        int safePage = Math.max(page, 0);
        Pageable pageable = near
                ? PageRequest.of(safePage, safeSize)
                : PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "createdAt"));
        Page<Spot> result = spotRepository.findAll(SpotSpecs.filter(minQuiet, category, purpose, q, lat, lng, radius), pageable);
        return PageResponse.of(result.map(s -> toResponse(s, email, lat, lng)));
    }

    @Transactional(readOnly = true)
    public SpotResponse get(Long id, String email) {
        return toResponse(findSpot(id), email, null, null);
    }

    @Transactional
    public SpotResponse create(String email, SpotRequest req) {
        Spot spot = new Spot();
        spot.setCreatedBy(findUser(email));
        boolean moved = spot.getLatitude() != req.latitude() || spot.getLongitude() != req.longitude();
        apply(spot, req);
        if (moved || spot.getAddress() == null) {
            spot.setAddress(geocodingService.reverse(spot.getLatitude(), spot.getLongitude()).orElse(spot.getAddress()));
        }
        spot.setAddress(geocodingService.reverse(spot.getLatitude(), spot.getLongitude()).orElse(null));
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
        return new SpotResponse(s.getId(), s.getTitle(), s.getDescription(), s.getAddress(), s.getLatitude(), s.getLongitude(),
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