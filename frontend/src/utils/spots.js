export const CATEGORIES = [
    { value: 'CAFE', label: 'Cafe' },
    { value: 'LIBRARY', label: 'Library' },
    { value: 'PARK', label: 'Park' },
    { value: 'NOOK', label: 'Hidden Nook' },
];
export const PURPOSES = [
    { value: 'RELAX', label: 'Relax' },
    { value: 'READ', label: 'Read' },
    { value: 'STUDY', label: 'Study' },
    { value: 'WORK', label: 'Work' },
];
export const QUIET_LABELS = { 5: 'Silently quiet', 4: 'Quiet', 3: 'Moderate', 2: 'Noisy', 1: 'Loud' };
export const COMFORT_LABELS = { 5: 'Very comfortable', 4: 'Comfortable', 3: 'Okay', 2: 'Uncomfortable', 1: 'Very uncomfortable' };
export const labelOf = (list, value) => list.find((i) => i.value === value)?.label || value;
export const rating = (spot, key) => (spot.reviewCount ? spot[key].toFixed(1) : 'No ratings');