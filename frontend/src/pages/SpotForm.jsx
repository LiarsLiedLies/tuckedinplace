import { useEffect, useState } from 'react';
import { useNavigate, useParams } from 'react-router-dom';
import api from '../api/axios';
import { DEFAULT_CENTER, LocationPicker } from '../components/maps';
import { CATEGORIES, PURPOSES } from '../utils/spots';

export default function SpotForm() {
    const { id } = useParams();
    const editing = Boolean(id);
    const navigate = useNavigate();
    const [form, setForm] = useState({ title: '', description: '', category: 'CAFE', purpose: 'STUDY' });
    const [point, setPoint] = useState(null);
    const [center, setCenter] = useState(DEFAULT_CENTER);
    const [error, setError] = useState('');
    const [saving, setSaving] = useState(false);
    const [blocked, setBlocked] = useState(false);

    useEffect(() => {
        if (!editing) return;
        api
            .get(`/api/spots/${id}`)
            .then(({ data }) => {
                if (!data.mine) return setBlocked(true);
                setForm({ title: data.title, description: data.description || '', category: data.category, purpose: data.purpose });
                setPoint({ lat: data.latitude, lng: data.longitude });
                setCenter([data.latitude, data.longitude]);
            })
            .catch((err) => setError(err.response?.data?.message || 'Could not load spot'));
    }, [id, editing]);

    const onChange = (e) => setForm({ ...form, [e.target.name]: e.target.value });

    const useMyLocation = () => {
        if (!navigator.geolocation) return setError('Geolocation is not supported by this browser');
        navigator.geolocation.getCurrentPosition(
            (p) => {
                const here = { lat: p.coords.latitude, lng: p.coords.longitude };
                setPoint(here);
                setCenter([here.lat, here.lng]);
            },
            () => setError('Could not get your location. Click the map instead.')
        );
    };

    const onSubmit = async (e) => {
        e.preventDefault();
        setError('');
        if (!form.title.trim()) return setError('Title is required');
        if (!point) return setError('Click the map to choose the spot location');
        setSaving(true);
        try {
            const payload = { ...form, latitude: point.lat, longitude: point.lng };
            const { data } = editing ? await api.put(`/api/spots/${id}`, payload) : await api.post('/api/spots', payload);
            navigate(`/spots/${data.id}`);
        } catch (err) {
            setError(err.response?.data?.message || 'Could not save the spot');
        } finally {
            setSaving(false);
        }
    };

    if (blocked) return <div className="container"><p className="error">You can only edit your own spots.</p></div>;

    return (
        <div className="card wide">
            <h2>{editing ? 'Edit spot' : 'Add a quiet spot'}</h2>
            <form onSubmit={onSubmit}>
                <label>Title</label>
                <input name="title" value={form.title} onChange={onChange} />
                <label>Description</label>
                <textarea name="description" rows={3} value={form.description} onChange={onChange} />
                <label>Place type</label>
                <select name="category" value={form.category} onChange={onChange}>
                    {CATEGORIES.map((c) => <option key={c.value} value={c.value}>{c.label}</option>)}
                </select>
                <label>Purpose</label>
                <select name="purpose" value={form.purpose} onChange={onChange}>
                    {PURPOSES.map((p) => <option key={p.value} value={p.value}>{p.label}</option>)}
                </select>
                <label>Location (click the map to drop a pin)</label>
                <LocationPicker value={point} onChange={setPoint} center={center} />
                <button type="button" className="secondary" onClick={useMyLocation}>Use my location</button>
                {point && <small>Selected: {point.lat.toFixed(5)}, {point.lng.toFixed(5)}</small>}
                {error && <p className="error">{error}</p>}
                <button type="submit" disabled={saving}>{saving ? 'Saving...' : editing ? 'Save changes' : 'Add spot'}</button>
            </form>
        </div>
    );
}