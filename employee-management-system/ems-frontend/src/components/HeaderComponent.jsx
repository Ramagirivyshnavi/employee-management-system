
import React, { useState } from 'react';
import { Link, useLocation } from 'react-router-dom';

const HeaderComponent = () => {
    const location = useLocation();
    const [menuOpen, setMenuOpen] = useState(false);

    const closeMenu = () => setMenuOpen(false);

    const navLinkClass = (path) =>
        `nav-link ems-nav-link ${
            location.pathname === path ? 'active' : ''
        }`;

    return (
        <header>
            <nav className="navbar navbar-expand-lg navbar-dark ems-navbar">
                <div className="container-fluid">

                    <Link
                        className="navbar-brand"
                        to="/"
                        onClick={closeMenu}
                    >
                        Employee Management System
                    </Link>

                    <button
                        className="navbar-toggler"
                        type="button"
                        onClick={() => setMenuOpen((prev) => !prev)}
                        aria-controls="emsNavbar"
                        aria-expanded={menuOpen}
                        aria-label="Toggle navigation"
                    >
                        <span className="navbar-toggler-icon"></span>
                    </button>

                    <div
                        className={`collapse navbar-collapse ${
                            menuOpen ? 'show' : ''
                        }`}
                        id="emsNavbar"
                    >
                        <ul className="navbar-nav ms-auto">

                            <li className="nav-item">
                                <Link
                                    className={navLinkClass('/')}
                                    to="/"
                                    onClick={closeMenu}
                                >
                                    Home
                                </Link>
                            </li>

                            <li className="nav-item">
                                <Link
                                    className={navLinkClass('/employees')}
                                    to="/employees"
                                    onClick={closeMenu}
                                >
                                    Employees
                                </Link>
                            </li>

                            <li className="nav-item">
                                <Link
                                    className={navLinkClass('/departments')}
                                    to="/departments"
                                    onClick={closeMenu}
                                >
                                    Departments
                                </Link>
                            </li>

                        </ul>
                    </div>

                </div>
            </nav>
        </header>
    );
};

export default HeaderComponent;

