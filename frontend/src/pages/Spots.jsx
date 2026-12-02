import { useEffect, useState } from 'react';
import { Link } from 'react-router-dom';
import api from '../api/axios';
import { DEFAULT_CENTER, SpotsMap } from '../components/maps';
import { CATEGORIES, PURPOSES, labelOf, rating } from '../utils/spots';

const EMPTY = { minQuiet: '', category: '', purpose: '', q: '' };

export default function Spots() {
    const [filters, setFilters] = useState(EMPTY);
    const [pos, setPos] = useState(null);
    const [radius, setRadius] = useState('10');
    const [spots, setSpots] = useState([]);
    const [loading, setLoading] = useState(true);
    const [error, setError] = useState('');

    useEffect(() => {
        const timer = setTimeout(() => {
            const params = {};
            Object.entries(filters).forEach(([k, v]) => {
                if (v !== '') params[k] = v;
            });
            if (pos) {
                params.lat = pos.lat;
                params.lng = pos.lng;
                params.radiusKm = radius;
            }
            setLoading(true);
            api
                .get('/api/spots', { params })
                .then(({ data }) => {
                    setSpots(data);
                    setError('');
                })
                .catch((err) => setError(err.response?.data?.message || 'Could not load spots'))
                .finally(() => setLoading(false));
        }, 300);
        return () => clearTimeout(timer);
    }, [filters, pos, radius]);

    const onChange = (e) => setFilters({ ...filters, [e.target.name]: e.target.value });

    const locate = () => {
        if (!navigator.geolocation) return setError('Geolocation is not supported by this browser');
        navigator.geolocation.getCurrentPosition(
            (p) => setPos({ lat: p.coords.latitude, lng: p.coords.longitude }),
            () => setError('Could not get your location. Allow location access and try again.')
        );
    };

    const clear = () => {
        setFilters(EMPTY);
        setPos(null);
    };

    return (
        <div className="container wide">
            <h1>Browse quiet spots</h1>
            <div className="filters">
                <input name="q" placeholder="Search title or description" value={filters.q} onChange={onChange} />
                <select name="minQuiet" value={filters.minQuiet} onChange={onChange}>
                    <option value="">Any quietness</option>
                    <option value="3">Quietness 3.0+</option>
                    <option value="4">Quietness 4.0+</option>
                    <option value="4.5">Quietness 4.5+</option>
                </select>
                <select name="category" value={filters.category} onChange={onChange}>
                    <option value="">All place types</option>
                    {CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
                </select>
                <select name="purpose" value={filters.purpose} onChange={onChange}>
                    <option value="">All purposes</option>
                    {PURPOSES.map((p) => <option key={p.value} value={p.value}>{p.label}</option>)}
                </select>
                <button type="button" onClick={locate}>Near me</button>
                {pos && (
                    <select value={radius} onChange={(e) => setRadius(e.target.value)}>
                        <option value="2">Within 2 km</option>
                        <option value="5">Within 5 km</option>
                        <option value="10">Within 10 km</option>
                        <option value="25">Within 25 km</option>
                    </select>
                )}
                <button type="button" className="secondary" onClick={clear}>Clear</button>
            </div>
            {error && <p className="error">{error}</p>}
            <div className="layout">
                <SpotsMap spots={spots} center={pos ? [pos.lat, pos.lng] : DEFAULT_CENTER} fit={!pos} />
                <div className="list">
                    {loading && <p>Loading...</p>}
                    {!loading && spots.length === 0 && <p>No spots match these filters.</p>}
                    {spots.map((s) => (
                        <div key={s.id} className="spot-card">
                            <Link to={`/spots/${s.id}`}><strong>{s.title}</strong></Link>
                            <div>
                                <span className="tag">{labelOf(CATEGORIES, s.category)}</span>
                                <span className="tag">{labelOf(PURPOSES, s.purpose)}</span>
                            </div>
                            <div>Quietness {rating(s, 'avgQuiet')} · Comfort {rating(s, 'avgComfort')} ({s.reviewCount})</div>
                            {s.distanceKm != null && <div>{s.distanceKm} km away</div>}
                        </div>
                    ))}
                </div>
            </div>
        </div>
    );
}