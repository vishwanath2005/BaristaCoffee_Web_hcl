import React, { useState } from 'react';
import { useNavigate } from 'react-router-dom';
import { ArrowLeft, Play, AlertCircle, CheckCircle, Coffee, Clock, Users, Timer, AlertTriangle } from 'lucide-react';
import axios from 'axios';

export default function SimulationCheckerPage() {
    const navigate = useNavigate();
    const [startTime, setStartTime] = useState('07:00');
    const [endTime, setEndTime] = useState('11:00');
    const [orderCounts, setOrderCounts] = useState({
        "Cold Brew": 50,
        "Espresso": 40,
        "Americano": 40,
        "Cappuccino": 30,
        "Latte": 30,
        "Specialty (Mocha)": 10
    });
    const [result, setResult] = useState(null);
    const [loading, setLoading] = useState(false);
    const [error, setError] = useState(null);

    const handleCountChange = (coffee, val) => {
        setOrderCounts(prev => ({ ...prev, [coffee]: Math.max(0, parseInt(val) || 0) }));
    };

    const runSimulation = async () => {
        setLoading(true);
        setError(null);
        setResult(null);
        try {
            const orders = Object.entries(orderCounts).map(([coffeeName, count]) => ({
                coffeeName,
                count
            })).filter(o => o.count > 0);

            const payload = {
                startTime,
                endTime,
                orders
            };

            const response = await axios.post('http://localhost:8080/api/simulate', payload, {
                headers: { 'Content-Type': 'application/json' }
            });

            setResult(response.data);
        } catch (err) {
            console.error("Simulation failed:", err);
            if (err.response && err.response.data) {
                // Backend strict validation message
                setError(err.response.data);
            } else {
                setError("Failed to run simulation. Ensure backend is running.");
            }
        } finally {
            setLoading(false);
        }
    };

    const totalOrders = Object.values(orderCounts).reduce((a, b) => a + b, 0);

    return (
        <div className="min-h-screen bg-[#FFF8F0] p-6 font-sans text-stone-800">
            {/* Header */}
            <div className="max-w-7xl mx-auto mb-8 flex flex-col md:flex-row md:items-center justify-between gap-4">
                <div>
                    <button onClick={() => navigate('/')} className="flex items-center text-stone-500 hover:text-stone-800 mb-2 transition-colors">
                        <ArrowLeft size={18} className="mr-1" /> Back to Home
                    </button>
                    <h1 className="text-3xl font-bold text-stone-900 flex items-center gap-3">
                        <div className="p-2 bg-stone-900 rounded-lg text-white">
                            <Coffee size={24} />
                        </div>
                        Analytics Lab <span className="text-stone-400 font-normal">| Custom Simulation</span>
                    </h1>
                    <p className="text-stone-500 mt-1 ml-14">Faculty Evaluation Mode • Strict Constraints Active</p>
                </div>

                {result && (
                    <div className={`px-6 py-3 rounded-xl border-l-4 shadow-sm flex items-center gap-3 ${result.averageWaitingTimeMinutes < 10
                            ? "bg-emerald-50 border-emerald-500 text-emerald-800"
                            : "bg-red-50 border-red-500 text-red-800"
                        }`}>
                        {result.averageWaitingTimeMinutes < 10 ? <CheckCircle size={24} /> : <AlertTriangle size={24} />}
                        <div>
                            <div className="font-bold text-lg">
                                {result.averageWaitingTimeMinutes < 10 ? "SYSTEM COMPLIANT" : "CONSTRAINT VIOLATION"}
                            </div>
                            <div className="text-xs opacity-90">
                                {result.averageWaitingTimeMinutes < 10
                                    ? "Average wait is within 10 min limit."
                                    : "Average wait exceeds 10 min limit."}
                            </div>
                        </div>
                    </div>
                )}
            </div>

            <div className="max-w-7xl mx-auto grid grid-cols-1 lg:grid-cols-12 gap-8">
                {/* LEFT COLUMN: Controls */}
                <div className="lg:col-span-4 space-y-6">
                    <div className="bg-white p-6 rounded-2xl shadow-sm border border-stone-100">
                        <h2 className="text-lg font-bold text-stone-800 mb-4 flex items-center gap-2">
                            <Users size={18} className="text-amber-600" />
                            Simulation Input
                        </h2>

                        {/* Time Control */}
                        <div className="grid grid-cols-2 gap-4 mb-6">
                            <div>
                                <label className="block text-xs font-semibold text-stone-500 uppercase tracking-wider mb-1">Start Time</label>
                                <input type="time" value={startTime} onChange={e => setStartTime(e.target.value)}
                                    className="w-full p-2 bg-stone-50 border border-stone-200 rounded-lg focus:ring-2 focus:ring-amber-500 outline-none font-mono text-sm" />
                            </div>
                            <div>
                                <label className="block text-xs font-semibold text-stone-500 uppercase tracking-wider mb-1">End Time</label>
                                <input type="time" value={endTime} onChange={e => setEndTime(e.target.value)}
                                    className="w-full p-2 bg-stone-50 border border-stone-200 rounded-lg focus:ring-2 focus:ring-amber-500 outline-none font-mono text-sm" />
                            </div>
                        </div>

                        {/* Order Mix */}
                        <div className="space-y-3 mb-6">
                            <label className="block text-xs font-semibold text-stone-500 uppercase tracking-wider">Drink Mix ({totalOrders} Total)</label>
                            {Object.keys(orderCounts).map(coffee => (
                                <div key={coffee} className="flex items-center justify-between p-2 hover:bg-stone-50 rounded-lg transition-colors">
                                    <span className="text-sm font-medium text-stone-700">{coffee}</span>
                                    <input type="number" min="0" value={orderCounts[coffee]}
                                        onChange={(e) => handleCountChange(coffee, e.target.value)}
                                        className="w-20 p-1 text-center bg-white border border-stone-200 rounded-md text-sm font-mono focus:border-amber-500 outline-none" />
                                </div>
                            ))}
                        </div>

                        <button onClick={runSimulation} disabled={loading}
                            className={`w-full py-4 rounded-xl font-bold text-white shadow-lg transition-all transform active:scale-95 flex justify-center items-center gap-2
                            ${loading ? 'bg-stone-400 cursor-wait' : 'bg-stone-900 hover:bg-stone-800'}`}>
                            {loading ? (
                                <>Processing logic...</>
                            ) : (
                                <><Play size={18} fill="currentColor" /> Run Simulation</>
                            )}
                        </button>

                        <p className="text-xs text-center text-stone-400 mt-4">
                            Simulated Environment: 3 Baristas · Priority Queue · Emergency Boosts
                        </p>
                    </div>

                    {error && (
                        <div className="bg-red-50 border-l-4 border-red-500 p-4 rounded-xl shadow-sm animate-pulse">
                            <div className="flex gap-3">
                                <AlertCircle className="text-red-600 shrink-0" />
                                <div>
                                    <h3 className="font-bold text-red-800">Simulation Rejected</h3>
                                    <p className="text-sm text-red-700 mt-1">{error}</p>
                                </div>
                            </div>
                        </div>
                    )}
                </div>

                {/* RIGHT COLUMN: Results */}
                <div className="lg:col-span-8 space-y-6">
                    {!result ? (
                        <div className="h-full flex flex-col items-center justify-center bg-white rounded-3xl border-2 border-dashed border-stone-200 p-12 text-stone-400">
                            <div className="w-16 h-16 bg-stone-50 rounded-full flex items-center justify-center mb-4">
                                <Timer size={32} />
                            </div>
                            <h3 className="text-xl font-medium text-stone-500">Ready to Simulate</h3>
                            <p className="max-w-md text-center mt-2">Configure parameters on the left and run the simulation to verify if the 3-barista system can handle the load under 10 minutes avg wait.</p>
                        </div>
                    ) : (
                        <>
                            {/* Summary Stats */}
                            <div className="grid grid-cols-2 md:grid-cols-4 gap-4">
                                <StatCard label="Avg Wait Time" value={`${result.averageWaitingTimeMinutes} min`}
                                    sub="Target: < 10m"
                                    status={result.averageWaitingTimeMinutes < 10 ? 'success' : 'error'} />
                                <StatCard label="Max Wait Time" value={`${result.maxWaitingTimeMinutes} min`}
                                    sub="Target: ≤ 10m"
                                    status={result.maxWaitingTimeMinutes <= 10 ? 'neutral' : 'warning'} />
                                <StatCard label="Total Production" value={result.totalOrders}
                                    sub="Completed Orders" icon={<Coffee size={16} />} />
                                <StatCard label="Emergency Boosts" value={result.emergencyBoostCount}
                                    sub="Critical Interventions"
                                    status={result.emergencyBoostCount > 0 ? 'warning' : 'neutral'} />
                            </div>

                            {/* Barista Stats */}
                            <div className="bg-white rounded-2xl shadow-sm border border-stone-100 p-6">
                                <h3 className="text-sm font-bold text-stone-500 uppercase tracking-wider mb-6">Barista Workload (3 Active)</h3>
                                <div className="grid grid-cols-1 md:grid-cols-3 gap-6">
                                    {['Barista 1', 'Barista 2', 'Barista 3'].map((name, i) => {
                                        const count = result.baristaOrderCount[name] || 0;
                                        const load = result.baristaLoadMinutes[name] || 0;
                                        return (
                                            <div key={name} className="relative overflow-hidden rounded-xl border border-stone-100 bg-stone-50 p-5">
                                                <div className="absolute top-0 right-0 p-2 opacity-10">
                                                    <Users size={64} />
                                                </div>
                                                <div className="relative z-10">
                                                    <h4 className="font-bold text-stone-900 mb-1">{name}</h4>
                                                    <div className="text-3xl font-bold text-amber-600 mb-1">{count}</div>
                                                    <div className="text-xs text-stone-500 font-medium uppercase tracking-wide">Orders Processed</div>
                                                    <div className="mt-4 pt-4 border-t border-stone-200 flex justify-between items-center">
                                                        <span className="text-xs text-stone-500">Active Time</span>
                                                        <span className="font-mono text-sm font-bold text-stone-700">{load}m</span>
                                                    </div>
                                                </div>
                                            </div>
                                        );
                                    })}
                                </div>
                            </div>

                            {/* Detailed Timeline */}
                            <div className="bg-white rounded-2xl shadow-sm border border-stone-100 overflow-hidden">
                                <div className="p-6 border-b border-stone-100 flex justify-between items-center">
                                    <h3 className="text-sm font-bold text-stone-500 uppercase tracking-wider">Order Execution Timeline</h3>
                                    <span className="text-xs bg-stone-100 text-stone-600 px-2 py-1 rounded">Sorted by Time</span>
                                </div>
                                <div className="overflow-x-auto max-h-[500px]">
                                    <table className="w-full text-sm text-left">
                                        <thead className="bg-[#FFF8F0] text-stone-600 font-semibold sticky top-0 z-10">
                                            <tr>
                                                <th className="p-4 rounded-tl-lg">ID</th>
                                                <th className="p-4">Drink</th>
                                                <th className="p-4">Staff</th>
                                                <th className="p-4">Time Window</th>
                                                <th className="p-4 text-right">Wait Time</th>
                                                <th className="p-4 text-center">Status</th>
                                            </tr>
                                        </thead>
                                        <tbody className="divide-y divide-stone-100">
                                            {result.orderTimeline.map((log) => (
                                                <tr key={log.orderId} className={`hover:bg-stone-50 transition-colors ${log.emergencyBoost ? 'bg-red-50/50' : ''}`}>
                                                    <td className="p-4 font-mono text-xs text-stone-400">#{log.orderId}</td>
                                                    <td className="p-4 font-medium text-stone-800">{log.coffeeName}</td>
                                                    <td className="p-4 text-stone-500">{log.assignedBarista}</td>
                                                    <td className="p-4 font-mono text-xs text-stone-500">
                                                        {log.arrivalTime} → {log.endTime}
                                                    </td>
                                                    <td className="p-4 text-right font-bold tabular-nums">
                                                        {log.waitTimeMinutes}m
                                                    </td>
                                                    <td className="p-4 text-center">
                                                        {log.emergencyBoost ? (
                                                            <span className="inline-flex items-center gap-1 px-2 py-1 rounded-full bg-red-100 text-red-700 text-xs font-bold">
                                                                <AlertTriangle size={10} /> BOOST
                                                            </span>
                                                        ) : log.waitTimeMinutes > 8 ? (
                                                            <span className="inline-flex px-2 py-1 rounded-full bg-amber-100 text-amber-700 text-xs font-bold">
                                                                WARNING
                                                            </span>
                                                        ) : (
                                                            <span className="inline-flex px-2 py-1 rounded-full bg-emerald-100 text-emerald-700 text-xs font-bold">
                                                                GOOD
                                                            </span>
                                                        )}
                                                    </td>
                                                </tr>
                                            ))}
                                        </tbody>
                                    </table>
                                </div>
                            </div>
                        </>
                    )}
                </div>
            </div>
        </div>
    );
}

function StatCard({ label, value, sub, status = 'neutral', icon }) {
    const statusStyles = {
        neutral: 'bg-white border-stone-100 text-stone-900',
        success: 'bg-emerald-50 border-emerald-200 text-emerald-900',
        warning: 'bg-amber-50 border-amber-200 text-amber-900',
        error: 'bg-red-50 border-red-200 text-red-900'
    };

    return (
        <div className={`p-5 rounded-2xl border shadow-sm flex flex-col justify-between ${statusStyles[status]}`}>
            <div className="flex justify-between items-start mb-2">
                <span className={`text-xs font-bold uppercase tracking-wider opacity-70`}>{label}</span>
                {icon && <span className="opacity-50">{icon}</span>}
            </div>
            <div>
                <div className="text-2xl font-black mb-1">{value}</div>
                {sub && <div className="text-xs opacity-70 font-medium">{sub}</div>}
            </div>
        </div>
    );
}
