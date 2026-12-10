import { useCallback, useEffect, useState } from 'react';
import { Link, useNavigate, useParams } from 'react-router-dom';
import api from '../api/axios';
import { useAuth } from '../context/AuthContext';
import { SpotsMap } from '../components/maps';
import { CATEGORIES, COMFORT_LABELS, PURPOSES, QUIET_LABELS, labelOf, rating } from '../utils/spots';

export default function SpotDetail() {
    const { id } = useParams();
    const { user } = useAuth();
    const navigate = useNavigate();
    const [spot, setSpot] = useState(null);
    const [reviews, setReviews] = useState([]);
    const [form, setForm] = useState({ quietnessRating: '5', comfortRating: '4', howItFelt: '' });
    const [error, setError] = useState('');
    const [message, setMessage] = useState('');
    const [saving, setSaving] = useState(false);
    const [hasMine, setHasMine] = useState(false);
    const [reviewInfo, setReviewInfo] = useState({ page: 0, totalPages: 1 });

    const load = useCallback(async () => {
        try {
            const [s, r] = await Promise.all([
                api.get(`/api/spots/${id}`),
                api.get(`/api/spots/${id}/reviews`, { params: { page: 0, size: 10 } }),
            ]);
            setSpot(s.data);
            setReviews(r.data.content);
            setReviewInfo({ page: r.data.page, totalPages: r.data.totalPages });
            try {
                const m = await api.get(`/api/spots/${id}/reviews/mine`);
                setForm({ quietnessRating: String(m.data.quietnessRating), comfortRating: String(m.data.comfortRating), howItFelt: m.data.howItFelt || '' });
                setHasMine(true);
            } catch {
                setHasMine(false);
            }
        } catch (err) {
            setError(err.response?.data?.message || 'Could not load this spot');
        }
    }, [id]);

    const loadMoreReviews = async () => {
        try {
            const { data } = await api.get(`/api/spots/${id}/reviews`, { params: { page: reviewInfo.page + 1, size: 10 } });
            setReviews((prev) => [...prev, ...data.content]);
            setReviewInfo({ page: data.page, totalPages: data.totalPages });
        } catch (err) {
            setError(err.response?.data?.message || 'Could not load more reviews');
        }
    };

    useEffect(() => {
        load();
    }, [load]);

    const submitReview = async (e) => {
        e.preventDefault();
        setError('');
        setMessage('');
        setSaving(true);
        try {
            await api.put(`/api/spots/${id}/reviews`, {
                quietnessRating: Number(form.quietnessRating),
                comfortRating: Number(form.comfortRating),
                howItFelt: form.howItFelt,
            });
            setMessage('Review saved');
            await load();
        } catch (err) {
            setError(err.response?.data?.message || 'Could not save the review');
        } finally {
            setSaving(false);
        }
    };

    const deleteReview = async () => {
        if (!window.confirm('Delete your review?')) return;
        setError('');
        setMessage('');
        try {
            await api.delete(`/api/spots/${id}/reviews/mine`);
            setForm({ quietnessRating: '5', comfortRating: '4', howItFelt: '' });
            setMessage('Review deleted');
            await load();
        } catch (err) {
            setError(err.response?.data?.message || 'Could not delete the review');
        }
    };

    const deleteSpot = async () => {
        if (!window.confirm('Delete this spot and its reviews?')) return;
        try {
            await api.delete(`/api/spots/${id}`);
            navigate('/spots');
        } catch (err) {
            setError(err.response?.data?.message || 'Could not delete the spot');
        }
    };

    if (!spot) return <div className="container">{error ? <p className="error">{error}</p> : 'Loading...'}</div>;

    return (
        <div className="container wide">
            <p><Link to="/spots">&larr; Back to spots</Link></p>
            <h1>{spot.title}</h1>
            <div>
                <span className="tag">{labelOf(CATEGORIES, spot.category)}</span>
                <span className="tag">{labelOf(PURPOSES, spot.purpose)}</span>
            </div>
            <p>{spot.description || 'No description provided.'}</p>
            {spot.address && <p><small>Address: {spot.address}</small></p>}
            <p>
                <strong>Quietness:</strong> {rating(spot, 'avgQuiet')} / 5 &nbsp; <strong>Comfort:</strong> {rating(spot, 'avgComfort')} / 5
                &nbsp; ({spot.reviewCount} {spot.reviewCount === 1 ? 'review' : 'reviews'})
            </p>
            <p><small>Added by {spot.createdByName}. For quietness, 5 is silently quiet and 1 is loud.</small></p>
            {(spot.mine || user.role === 'ADMIN') && (
                <p>
                    {spot.mine && <Link to={`/spots/${spot.id}/edit`}><button type="button">Edit spot</button></Link>}{' '}
                    <button type="button" className="danger" onClick={deleteSpot}>Delete spot</button>
                </p>
            )}
            <SpotsMap spots={[spot]} center={[spot.latitude, spot.longitude]} zoom={15} />

            <h2>Rate this spot</h2>
            {spot.mine ? (
                <p>You cannot rate your own spot.</p>
            ) : (
                <form onSubmit={submitReview} className="card wide" style={{ margin: '0 0 16px' }}>
                    <label>Quietness level</label>
                    <select value={form.quietnessRating} onChange={(e) => setForm({ ...form, quietnessRating: e.target.value })}>
                        {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} - {QUIET_LABELS[n]}</option>)}
                    </select>
                    <label>Comfort level (seating, lighting, crowd)</label>
                    <select value={form.comfortRating} onChange={(e) => setForm({ ...form, comfortRating: e.target.value })}>
                        {[5, 4, 3, 2, 1].map((n) => <option key={n} value={n}>{n} - {COMFORT_LABELS[n]}</option>)}
                    </select>
                    <label>How it felt</label>
                    <textarea rows={3} value={form.howItFelt} onChange={(e) => setForm({ ...form, howItFelt: e.target.value })} />
                    {error && <p className="error">{error}</p>}
                    {message && <p className="success">{message}</p>}
                    <button type="submit" disabled={saving}>{hasMine ? 'Update my review' : 'Submit review'}</button>
                    {hasMine && <button type="button" className="danger" onClick={deleteReview}>Delete my review</button>}
                </form>
            )}
            {spot.mine && error && <p className="error">{error}</p>}

            <h2>Reviews</h2>
            {reviews.length === 0 && <p>No reviews yet.</p>}
            {reviews.map((r) => (
                <div key={r.id} className="review">
                    <strong>{r.userName}</strong> {r.mine && <span className="tag">You</span>}
                    <div>Quietness {r.quietnessRating} ({QUIET_LABELS[r.quietnessRating]}) · Comfort {r.comfortRating} ({COMFORT_LABELS[r.comfortRating]})</div>
                    {r.howItFelt && <div>{r.howItFelt}</div>}
                </div>
            ))}
            {reviewInfo.page + 1 < reviewInfo.totalPages && (
                <button type="button" className="secondary" onClick={loadMoreReviews}>Load more reviews</button>
            )}
        </div>
    );
}