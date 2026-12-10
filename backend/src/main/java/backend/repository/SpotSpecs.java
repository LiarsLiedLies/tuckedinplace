package backend.repository;

import backend.entity.PlaceType;
import backend.entity.PurposeTag;
import backend.entity.Spot;
import jakarta.persistence.criteria.Expression;
import jakarta.persistence.criteria.JoinType;
import jakarta.persistence.criteria.Predicate;
import org.springframework.data.jpa.domain.Specification;

import java.util.ArrayList;
import java.util.List;

public final class SpotSpecs {

    private SpotSpecs() {}

    public static Specification<Spot> filter(Double minQuiet, PlaceType category, PurposeTag purpose,
                                             String q, Double lat, Double lng, Double radiusKm) {
        return (root, query, cb) -> {
            boolean dataQuery = query != null && !Long.class.equals(query.getResultType());
            if (dataQuery) {
                root.fetch("createdBy", JoinType.LEFT);
            }
            List<Predicate> p = new ArrayList<>();
            if (minQuiet != null) p.add(cb.greaterThanOrEqualTo(root.<Double>get("avgQuiet"), minQuiet));
            if (category != null) p.add(cb.equal(root.get("category"), category));
            if (purpose != null) p.add(cb.equal(root.get("purpose"), purpose));
            if (q != null && !q.isBlank()) {
                String like = "%" + q.trim().toLowerCase().replace("\\", "\\\\").replace("%", "\\%").replace("_", "\\_") + "%";
                p.add(cb.or(
                        cb.like(cb.lower(root.<String>get("title")), like, '\\'),
                        cb.like(cb.lower(root.<String>get("description")), like, '\\'),
                        cb.like(cb.lower(root.<String>get("address")), like, '\\')));
            }
            if (lat != null && lng != null) {
                Expression<Double> dLat = cb.diff(root.<Double>get("latitude"), lat);
                Expression<Double> dLng = cb.prod(cb.diff(root.<Double>get("longitude"), lng), Math.cos(Math.toRadians(lat)));
                Expression<Double> dist2 = cb.sum(cb.prod(dLat, dLat), cb.prod(dLng, dLng));
                if (radiusKm != null) {
                    double deg = radiusKm / 111.195;
                    p.add(cb.le(dist2, deg * deg));
                }
                if (dataQuery) {
                    query.orderBy(cb.asc(dist2), cb.desc(root.get("createdAt")));
                }
            }
            return cb.and(p.toArray(new Predicate[0]));
        };
    }
}