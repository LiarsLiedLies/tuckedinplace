import { Link } from 'react-router-dom';
import { useAuth } from '../context/AuthContext';
import { dashboardPath } from '../utils/roles';

export default function NotFound() {
    const { user } = useAuth();
    return (
        <div className="container">
            <h1>404 - Page not found</h1>
            <p>The page you are looking for does not exist.</p>
            <Link to={user ? dashboardPath(user.role) : '/login'}>
                {user ? 'Back to my dashboard' : 'Go to login'}
            </Link>
        </div>
    );
}