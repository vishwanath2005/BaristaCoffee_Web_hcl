import React, { useState } from 'react';
import axios from 'axios';
import { useAuth } from '../context/AuthContext';
import { X, Award } from 'lucide-react';

const OrderForm = ({ drink, onClose, onOrderSuccess }) => {
    const { user } = useAuth();
    const [isLoyal, setIsLoyal] = useState(false);
    const [submitting, setSubmitting] = useState(false);

    const handleSubmit = async (e) => {
        e.preventDefault();
        setSubmitting(true);
        try {
            await axios.post('/api/orders', {
                customerName: user.username, // Use authenticated user's name
                drinkId: drink.id,
                isLoyal
            });
            onOrderSuccess();
            onClose();
        } catch (error) {
            console.error('Error placing order:', error);
            alert('Failed to place order');
        } finally {
            setSubmitting(false);
        }
    };

    return (
        <div className="fixed inset-0 bg-black/50 flex items-center justify-center p-4 z-50 backdrop-blur-sm">
            <div className="bg-white rounded-2xl w-full max-w-md p-6 shadow-xl transform transition-all">
                <div className="flex justify-between items-center mb-6">
                    <h2 className="text-2xl font-bold text-coffee-900">Place Order</h2>
                    <button onClick={onClose} className="p-2 hover:bg-gray-100 rounded-full transition-colors">
                        <X className="w-5 h-5" />
                    </button>
                </div>

                <div className="mb-6 p-4 bg-coffee-50 rounded-xl border border-coffee-100">
                    <p className="text-sm text-coffee-600 mb-1">You selected</p>
                    <p className="text-lg font-bold text-coffee-800">{drink.name}</p>
                    <p className="text-sm text-coffee-600 mt-1">${drink.price.toFixed(2)}</p>
                </div>

                <form onSubmit={handleSubmit} className="space-y-4">
                    {/* Name input removed, using authenticated user */}

                    <div
                        onClick={() => setIsLoyal(!isLoyal)}
                        className={`cursor-pointer p-4 rounded-xl border transition-all flex items-center gap-3 ${isLoyal ? 'border-coffee-500 bg-coffee-50' : 'border-gray-200 hover:border-coffee-300'
                            }`}
                    >
                        <div className={`p-2 rounded-full ${isLoyal ? 'bg-coffee-500 text-white' : 'bg-gray-100 text-gray-400'}`}>
                            <Award className="w-5 h-5" />
                        </div>
                        <div>
                            <p className="font-medium text-gray-900">Loyalty Member</p>
                            <p className="text-xs text-gray-500">Get priority service (Demo)</p>
                        </div>
                    </div>

                    <button
                        type="submit"
                        disabled={submitting}
                        className="w-full btn-primary py-3 text-lg mt-4"
                    >
                        {submitting ? 'Placing Order...' : 'Confirm Order'}
                    </button>
                </form>
            </div>
        </div>
    );
};

export default OrderForm;
