
import { useState } from 'react';
import { Link, useNavigate } from 'react-router-dom';
import AuthService from '../services/AuthService';
import './Auth.css';

function EyeIcon({ visible }) {
    return (
        <svg
            xmlns="http://www.w3.org/2000/svg"
            width="21"
            height="21"
            viewBox="0 0 24 24"
            fill="none"
            stroke="currentColor"
            strokeWidth="2"
            strokeLinecap="round"
            strokeLinejoin="round"
            aria-hidden="true"
        >
            {visible ? (
                <>
                    <path d="M3 3l18 18" />
                    <path d="M10.6 10.6a2 2 0 0 0 2.8 2.8" />
                    <path d="M9.9 5.2A10.8 10.8 0 0 1 12 5c5 0 8.3 4.5 9 7-.3 1.1-1.1 2.5-2.4 3.7" />
                    <path d="M6.2 6.2C3.8 7.7 2.3 10 2 12c.7 2.5 4 7 10 7 1.2 0 2.3-.2 3.3-.6" />
                </>
            ) : (
                <>
                    <path d="M2 12s3.6-7 10-7 10 7 10 7-3.6 7-10 7-10-7-10-7Z" />
                    <circle cx="12" cy="12" r="3" />
                </>
            )}
        </svg>
    );
}

function Login() {
    const [email, setEmail] = useState('');
    const [password, setPassword] = useState('');
    const [showPassword, setShowPassword] = useState(false);
    const [error, setError] = useState('');
    const [loading, setLoading] = useState(false);

    const navigate = useNavigate();

    const handleLogin = async (e) => {
        e.preventDefault();
        setError('');
        setLoading(true);

        try {
            await AuthService.login({
                email: email.trim(),
                password
            });

            // Verify that the session is available.
            await AuthService.getCurrentAdmin();

            navigate('/', { replace: true });
        } catch (err) {
            setError(
                err.response?.data?.message ||
                'Login failed. Please check your credentials.'
            );
        } finally {
            setLoading(false);
        }
    };

    const passwordWrapperStyle = {
        position: 'relative',
        width: '100%'
    };

    const passwordInputStyle = {
        width: '100%',
        boxSizing: 'border-box',
        paddingRight: '46px'
    };

    const eyeButtonStyle = {
        position: 'absolute',
        right: '10px',
        top: '50%',
        transform: 'translateY(-50%)',
        display: 'flex',
        alignItems: 'center',
        justifyContent: 'center',
        padding: '5px',
        border: 'none',
        background: 'transparent',
        color: '#52657a',
        cursor: 'pointer'
    };

    return (
        <div className="auth-page">
            <form className="auth-card" onSubmit={handleLogin}>
                <h1>Admin Login</h1>
                <p>Sign in to your Employee Management System</p>

                {error && (
                    <div className="auth-error">{error}</div>
                )}

                <label htmlFor="login-email">Email</label>
                <input
                    id="login-email"
                    type="email"
                    value={email}
                    onChange={(e) => setEmail(e.target.value)}
                    placeholder="Enter your email"
                    autoComplete="username"
                    required
                />

                <label htmlFor="login-password">Password</label>
                <div style={passwordWrapperStyle}>
                    <input
                        id="login-password"
                        type={showPassword ? 'text' : 'password'}
                        value={password}
                        onChange={(e) => setPassword(e.target.value)}
                        placeholder="Enter your password"
                        autoComplete="current-password"
                        style={passwordInputStyle}
                        required
                    />
                    <button
                        type="button"
                        style={eyeButtonStyle}
                        onClick={() => setShowPassword((prev) => !prev)}
                        aria-label={
                            showPassword ? 'Hide password' : 'Show password'
                        }
                        aria-pressed={showPassword}
                    >
                        <EyeIcon visible={showPassword} />
                    </button>
                </div>

                <p className="auth-link">
                    <Link to="/forgot-password">
                        Forgot Password?
                    </Link>
                </p>

                <button type="submit" disabled={loading}>
                    {loading ? 'Signing in...' : 'Login'}
                </button>

                <p className="auth-link">
                    First time here?{' '}
                    <Link to="/register">Register Admin</Link>
                </p>
            </form>
        </div>
    );
}

export default Login;


