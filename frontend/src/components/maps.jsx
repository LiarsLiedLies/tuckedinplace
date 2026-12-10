import { useEffect } from 'react';
import { Link } from 'react-router-dom';
import L from 'leaflet';
import 'leaflet/dist/leaflet.css';
import { MapContainer, Marker, Popup, TileLayer, useMap, useMapEvents } from 'react-leaflet';
import icon from 'leaflet/dist/images/marker-icon.png';
import icon2x from 'leaflet/dist/images/marker-icon-2x.png';
import shadow from 'leaflet/dist/images/marker-shadow.png';
import { rating } from '../utils/spots';

const markerIcon = L.icon({
    iconUrl: icon,
    iconRetinaUrl: icon2x,
    shadowUrl: shadow,
    iconSize: [25, 41],
    iconAnchor: [12, 41],
    popupAnchor: [1, -34],
    shadowSize: [41, 41],
});

export const DEFAULT_CENTER = [10.3157, 123.8854];
const TILES = 'https://{s}.tile.openstreetmap.org/{z}/{x}/{y}.png';
const ATTRIBUTION = '&copy; OpenStreetMap contributors';

function View({ spots, center, fit, zoom }) {
    const map = useMap();
    const key = fit ? spots.map((s) => s.id).join(',') : `${center[0]},${center[1]}`;
    useEffect(() => {
        if (fit && spots.length) {
            map.fitBounds(spots.map((s) => [s.latitude, s.longitude]), { padding: [40, 40], maxZoom: 15 });
        } else {
            map.setView(center, zoom);
        }
    }, [map, key, zoom]);
    return null;
}

export function SpotsMap({ spots, center, fit = false, zoom = 13 }) {
    return (
        <MapContainer center={center} zoom={zoom} className="map">
            <TileLayer attribution={ATTRIBUTION} url={TILES} />
            <View spots={spots} center={center} fit={fit} zoom={zoom} />
            {spots.map((s) => (
                <Marker key={s.id} icon={markerIcon} position={[s.latitude, s.longitude]}>
                    <Popup>
                        <strong>{s.title}</strong>
                        <br />
                        Quietness: {rating(s, 'avgQuiet')}
                        <br />
                        <Link to={`/spots/${s.id}`}>View details</Link>
                    </Popup>
                </Marker>
            ))}
        </MapContainer>
    );
}

function ClickHandler({ onChange }) {
    useMapEvents({ click: (e) => onChange({ lat: e.latlng.lat, lng: e.latlng.lng }) });
    return null;
}

function Recenter({ center }) {
    const map = useMap();
    useEffect(() => {
        map.setView(center, 15);
    }, [map, center[0], center[1]]);
    return null;
}

export function LocationPicker({ value, onChange, center }) {
    return (
        <MapContainer center={center} zoom={14} className="map small">
            <TileLayer attribution={ATTRIBUTION} url={TILES} />
            <Recenter center={center} />
            <ClickHandler onChange={onChange} />
            {value && <Marker icon={markerIcon} position={[value.lat, value.lng]} />}
        </MapContainer>
    );
}