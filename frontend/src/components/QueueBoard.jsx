import React, { useState, useEffect } from 'react';
import axios from 'axios';
import { Clock, CheckCircle2, ListFilter, AlertCircle } from 'lucide-react';

const QueueBoard = ({ refreshTrigger }) => {
    const [orders, setOrders] = useState([]);

    const fetchOrders = async () => {
        try {
            const response = await axios.get('/api/orders');
            setOrders(response.data);
        } catch (error) {
            console.error('Error fetching queue:', error);
        }
    };

    useEffect(() => {
        fetchOrders();
        const interval = setInterval(fetchOrders, 3000); // Poll every 3s
        return () => clearInterval(interval);
    }, [refreshTrigger]);

    const handlePickup = async (orderId) => {
        try {
            await axios.put(`/api/orders/${orderId}/pickup`);
            fetchOrders();
        } catch (error) {
            console.error('Error picking up order:', error);
            alert('Could not pick up order');
        }
    };

    const waitingOrders = orders
        .filter(o => o.status === 'WAITING' || o.status === 'PLACED')
        .sort((a, b) => b.priorityScore - a.priorityScore);

    const preparingOrders = orders.filter(o => o.status === 'PREPARING')
        .sort((a, b) => a.estimatedCompletionTime?.localeCompare(b.estimatedCompletionTime));

    const readyOrders = orders.filter(o => o.status === 'READY_TO_PICKUP');

    return (
        <div className="grid grid-cols-1 lg:grid-cols-3 gap-6 h-[calc(100vh-200px)]">

            {/* WAITING COLUMN */}
            <div className="bg-gray-50 rounded-2xl p-4 border border-gray-200 flex flex-col">
                <div className="flex items-center gap-2 mb-4 text-gray-700">
                    <ListFilter className="w-5 h-5" />
                    <h2 className="font-bold text-lg">Waiting List ({waitingOrders.length})</h2>
                </div>
                <div className="flex-1 overflow-y-auto space-y-3">
                    {waitingOrders.map(order => (
                        <div key={order.id} className="bg-white p-4 rounded-xl shadow-sm border border-gray-100 flex justify-between items-center animate-pulse-warm">
                            <div>
                                <p className="font-bold text-gray-900">{order.customerName}</p>
                                <p className="text-sm text-gray-500">{order.drink.name}</p>
                                {order.loyal && <span className="text-[10px] bg-yellow-100 text-yellow-800 px-2 py-0.5 rounded-full font-medium">VIP</span>}
                            </div>
                            <div className="text-right">
                                <span className="text-xs font-mono text-gray-400">Score</span>
                                <p className="text-sm font-bold text-coffee-600">{order.priorityScore.toFixed(0)}</p>
                            </div>
                        </div>
                    ))}
                    {waitingOrders.length === 0 && (
                        <div className="text-center text-gray-400 py-8">Queue is empty</div>
                    )}
                </div>
            </div>

            {/* PREPARING COLUMN */}
            <div className="bg-coffee-50 rounded-2xl p-4 border border-coffee-100 flex flex-col">
                <div className="flex items-center gap-2 mb-4 text-coffee-800">
                    <Clock className="w-5 h-5" />
                    <h2 className="font-bold text-lg">Preparing ({preparingOrders.length})</h2>
                </div>
                <div className="flex-1 overflow-y-auto space-y-3">
                    {preparingOrders.map(order => (
                        <div key={order.id} className="bg-white p-4 rounded-xl shadow-md border-l-4 border-coffee-500">
                            <div className="flex justify-between items-start">
                                <div>
                                    <p className="font-bold text-gray-900">{order.customerName}</p>
                                    <p className="text-sm text-coffee-700">{order.drink.name}</p>
                                </div>
                                <Clock className="w-4 h-4 text-coffee-400 animate-spin-slow" />
                            </div>
                            <div className="mt-3 pt-3 border-t border-gray-100 flex justify-between text-xs text-gray-500">
                                <span>Barista: {order.assignedBarista?.name}</span>
                                <span>ETA: {order.estimatedCompletionTime ? new Date(order.estimatedCompletionTime).toLocaleTimeString([], { hour: '2-digit', minute: '2-digit' }) : 'Soon'}</span>
                            </div>
                        </div>
                    ))}
                    {preparingOrders.length === 0 && (
                        <div className="text-center text-coffee-300 py-8">Baristas represent!</div>
                    )}
                </div>
            </div>

            {/* READY TO PICKUP COLUMN */}
            <div className="bg-green-50 rounded-2xl p-4 border border-green-100 flex flex-col">
                <div className="flex items-center gap-2 mb-4 text-green-800">
                    <CheckCircle2 className="w-5 h-5" />
                    <h2 className="font-bold text-lg">Ready to Pickup ({readyOrders.length})</h2>
                </div>
                <div className="flex-1 overflow-y-auto space-y-3">
                    {readyOrders.map(order => (
                        <div key={order.id} className="bg-white p-4 rounded-xl shadow-lg border border-green-200 transform hover:scale-[1.02] transition-transform">
                            <div className="flex justify-between items-center mb-2">
                                <div>
                                    <p className="font-bold text-gray-900 text-lg">{order.customerName}</p>
                                    <p className="text-sm text-gray-500">{order.drink.name}</p>
                                </div>
                                <div className="bg-green-100 p-2 rounded-full">
                                    <CheckCircle2 className="w-6 h-6 text-green-600" />
                                </div>
                            </div>
                            <button
                                onClick={() => handlePickup(order.id)}
                                className="w-full mt-2 bg-green-600 hover:bg-green-700 text-white py-2 rounded-lg text-sm font-bold transition-colors shadow-md"
                            >
                                Pickup Order
                            </button>
                        </div>
                    ))}
                    {readyOrders.length === 0 && (
                        <div className="text-center text-green-300 py-8">No ready orders</div>
                    )}
                </div>
            </div>

        </div>
    );
};

export default QueueBoard;
