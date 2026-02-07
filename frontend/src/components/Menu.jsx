import React, { useState, useEffect } from 'react';
import axios from 'axios';
import { Coffee, Plus } from 'lucide-react';

const Menu = ({ onOrderClick }) => {
    const [drinks, setDrinks] = useState([]);
    const [loading, setLoading] = useState(true);

    useEffect(() => {
        const fetchMenu = async () => {
            try {
                const response = await axios.get('/api/menu');
                setDrinks(response.data);
            } catch (error) {
                console.error('Error fetching menu:', error);
            } finally {
                setLoading(false);
            }
        };
        fetchMenu();
    }, []);

    if (loading) return <div className="p-8 text-center">Loading menu...</div>;

    return (
        <div className="grid grid-cols-1 md:grid-cols-2 lg:grid-cols-3 gap-6">
            {drinks.map((drink) => (
                <div key={drink.id} className="card group">
                    <div className="flex justify-between items-start mb-4">
                        <div className="p-3 bg-coffee-100 rounded-lg group-hover:bg-coffee-200 transition-colors">
                            <Coffee className="w-6 h-6 text-coffee-700" />
                        </div>
                        <span className="font-bold text-lg">${drink.price.toFixed(2)}</span>
                    </div>

                    <h3 className="text-xl font-bold mb-1">{drink.name}</h3>
                    <p className="text-coffee-600 text-sm mb-4">Prep time: ~{drink.prepTimeMinutes} mins</p>

                    <button
                        onClick={() => onOrderClick(drink)}
                        className="w-full btn-primary flex items-center justify-center gap-2"
                    >
                        <Plus className="w-4 h-4" /> Order Now
                    </button>
                </div>
            ))}
        </div>
    );
};

export default Menu;
