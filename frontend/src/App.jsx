import React, { useState } from 'react';
import { BrowserRouter as Router, Routes, Route, Navigate, useLocation } from 'react-router-dom';
import { AuthProvider, useAuth } from './context/AuthContext';
import Menu from './components/Menu';
import OrderForm from './components/OrderForm';
import QueueBoard from './components/QueueBoard';
import LoginPage from './pages/LoginPage';
import SignupPage from './pages/SignupPage';
import { Coffee, LogOut, User as UserIcon } from 'lucide-react';

const ProtectedRoute = ({ children }) => {
    const { user, loading } = useAuth();
    const location = useLocation();

    if (loading) return <div className="min-h-screen flex items-center justify-center">Loading...</div>;

    if (!user) {
        return <Navigate to="/login" state={{ from: location }} replace />;
    }

    return children;
};

const MainLayout = () => {
    const [selectedDrink, setSelectedDrink] = useState(null);
    const [refreshTrigger, setRefreshTrigger] = useState(0);
    const { user, logout } = useAuth();

    const handleOrderSuccess = () => {
        setRefreshTrigger(prev => prev + 1);
    };

    return (
        <div className="min-h-screen bg-white">
            {/* Header */}
            <header className="bg-white border-b border-gray-100 sticky top-0 z-40 bg-opacity-90 backdrop-blur-md">
                <div className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 h-16 flex items-center justify-between">
                    <div className="flex items-center gap-3">
                        <div className="bg-coffee-600 p-2 rounded-lg text-white">
                            <Coffee className="w-6 h-6" />
                        </div>
                        <h1 className="text-xl font-bold text-coffee-900">Bean & Brew <span className="text-coffee-500 font-normal">Smart Queue</span></h1>
                    </div>
                    <div className="flex items-center gap-4">
                        <div className="hidden md:flex items-center gap-2 text-sm text-gray-600">
                            <UserIcon className="w-4 h-4" />
                            <span className="font-medium">{user?.username}</span>
                        </div>
                        <button
                            onClick={logout}
                            className="flex items-center gap-2 text-sm font-medium text-coffee-600 hover:text-coffee-800 transition-colors"
                        >
                            <LogOut className="w-4 h-4" />
                            <span className="hidden sm:inline">Logout</span>
                        </button>
                    </div>
                </div>
            </header>

            <main className="max-w-7xl mx-auto px-4 sm:px-6 lg:px-8 py-8">
                <div className="mb-12">
                    <h2 className="text-3xl font-bold text-gray-900 mb-6">Our Menu</h2>
                    <Menu onOrderClick={setSelectedDrink} />
                </div>

                <div className="pt-8 border-t border-gray-100">
                    <h2 className="text-3xl font-bold text-gray-900 mb-6">Live Status</h2>
                    <QueueBoard refreshTrigger={refreshTrigger} />
                </div>
            </main>

            {selectedDrink && (
                <OrderForm
                    drink={selectedDrink}
                    onClose={() => setSelectedDrink(null)}
                    onOrderSuccess={handleOrderSuccess}
                />
            )}
        </div>
    );
};

function App() {
    return (
        <AuthProvider>
            <Router>
                <Routes>
                    <Route path="/login" element={<LoginPage />} />
                    <Route path="/signup" element={<SignupPage />} />
                    <Route
                        path="/"
                        element={
                            <ProtectedRoute>
                                <MainLayout />
                            </ProtectedRoute>
                        }
                    />
                </Routes>
            </Router>
        </AuthProvider>
    );
}

export default App;
