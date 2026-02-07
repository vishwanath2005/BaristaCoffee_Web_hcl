import React, { useEffect, useState } from 'react';
import axios from 'axios';
import { BarChart, Bar, XAxis, YAxis, CartesianGrid, Tooltip, Legend, ResponsiveContainer } from 'recharts';
import { Clock, Users, Activity } from 'lucide-react';

const StatsPage = () => {
    const [stats, setStats] = useState([]);
    const [loading, setLoading] = useState(true);
    const [selectedTestId, setSelectedTestId] = useState(null);

    useEffect(() => {
        axios.get('/api/stats')
            .then(response => {
                setStats(response.data);
                if (response.data.length > 0) {
                    setSelectedTestId(response.data[0].testCaseId);
                }
                setLoading(false);
            })
            .catch(error => {
                console.error("Error fetching stats:", error);
                setLoading(false);
            });
    }, []);

    if (loading) return <div className="p-8 text-center text-coffee-700">Loading simulation data...</div>;

    const selectedTest = stats.find(s => s.testCaseId === selectedTestId);

    return (
        <div className="max-w-7xl mx-auto p-6 space-y-8">
            <div className="text-center space-y-2">
                <h1 className="text-3xl font-bold text-coffee-900">System Simulation & Performance Stats</h1>
                <p className="text-coffee-600">Algorithm Evaluation Dashboard</p>
            </div>

            {/* 1. Summary Comparison Table (Prioritized over charts/cards) */}
            <div className="bg-white rounded-xl shadow-lg border border-coffee-100 overflow-hidden">
                <div className="bg-coffee-50 px-6 py-4 border-b border-coffee-100">
                    <h2 className="text-lg font-bold text-coffee-800 flex items-center gap-2">
                        <Activity size={20} /> Simulation Summary Metrics
                    </h2>
                </div>
                <div className="overflow-x-auto">
                    <table className="w-full text-left border-collapse">
                        <thead>
                            <tr className="bg-coffee-50/50 text-coffee-700 uppercase text-xs font-bold border-b border-coffee-100">
                                <th className="px-6 py-3">Test Name</th>
                                <th className="px-6 py-3 text-right">Running Time</th>
                                <th className="px-6 py-3 text-right">Orders</th>
                                <th className="px-6 py-3 text-right">Avg Wait</th>
                                <th className="px-6 py-3 text-right">Max Wait</th>
                                <th className="px-6 py-3 text-right">Complaints</th>
                                <th className="px-6 py-3 text-center">Load Balance (B1 / B2 / B3)</th>
                                <th className="px-6 py-3 text-center">Action</th>
                            </tr>
                        </thead>
                        <tbody className="divide-y divide-coffee-50">
                            {stats.map((t) => (
                                <tr key={t.testCaseId} className={`hover:bg-coffee-50/30 transition-colors ${selectedTestId === t.testCaseId ? 'bg-coffee-50 border-l-4 border-l-coffee-600' : ''}`}>
                                    <td className="px-6 py-4 font-medium text-coffee-900">
                                        Test Case {t.testCaseId}
                                    </td>
                                    <td className="px-6 py-4 text-right text-coffee-600 font-mono text-sm">{t.timeWindow}</td>
                                    <td className="px-6 py-4 text-right text-coffee-800">{t.totalOrders}</td>
                                    <td className={`px-6 py-4 text-right font-bold ${t.averageWaitingTimeMinutes > 10 ? 'text-red-600' : 'text-green-600'}`}>
                                        {Math.round(t.averageWaitingTimeMinutes)} min
                                    </td>
                                    <td className="px-6 py-4 text-right text-coffee-800">{Math.round(t.maxWaitingTimeMinutes)} min</td>
                                    <td className={`px-6 py-4 text-right ${t.emergencyBoostCount > 10 ? 'text-orange-600 font-bold' : 'text-gray-400'}`}>
                                        {t.emergencyBoostCount}
                                    </td>
                                    <td className="px-6 py-4 text-center text-xs font-mono text-coffee-600">
                                        {Math.round(t.baristaLoadMinutes['Barista 1'] || 0)}m / {Math.round(t.baristaLoadMinutes['Barista 2'] || 0)}m / {Math.round(t.baristaLoadMinutes['Barista 3'] || 0)}m
                                    </td>
                                    <td className="px-6 py-4 text-center">
                                        <button
                                            onClick={() => setSelectedTestId(t.testCaseId)}
                                            className="text-coffee-600 hover:text-coffee-800 hover:underline text-sm font-medium"
                                        >
                                            View Analysis
                                        </button>
                                    </td>
                                </tr>
                            ))}
                        </tbody>
                    </table>
                </div>
            </div>

            {/* 2. Time Slot Analysis (Detailed View) */}
            {selectedTest && selectedTest.slots && (
                <div className="bg-white rounded-xl shadow-lg border border-coffee-100 overflow-hidden animate-fade-in">
                    <div className="bg-coffee-50 px-6 py-4 border-b border-coffee-100 flex justify-between items-center">
                        <h2 className="text-lg font-bold text-coffee-800 flex items-center gap-2">
                            <Clock size={20} /> Time Slot Analysis: Test Case {selectedTest.testCaseId}
                        </h2>
                        <span className="text-sm text-coffee-600 bg-white px-3 py-1 rounded border border-coffee-100 shadow-sm">
                            Orders: {selectedTest.totalOrders}
                        </span>
                    </div>

                    <div className="overflow-x-auto">
                        <table className="w-full text-left border-collapse">
                            <thead>
                                <tr className="bg-coffee-50/50 text-coffee-700 uppercase text-xs font-bold border-b border-coffee-100">
                                    <th className="px-6 py-3">Time Window</th>
                                    <th className="px-6 py-3 text-right">Arrived</th>
                                    <th className="px-6 py-3 text-right">Completed</th>
                                    <th className="px-6 py-3 text-right">Avg Wait</th>
                                    <th className="px-6 py-3 text-right">Max Wait</th>
                                    <th className="px-6 py-3 text-right">Timeout %</th>
                                    <th className="px-6 py-3 text-right">Fairness Violations</th>
                                    <th className="px-6 py-3 text-right">Utilization</th>
                                </tr>
                            </thead>
                            <tbody className="divide-y divide-coffee-50">
                                {selectedTest.slots.map((slot, idx) => (
                                    <tr key={idx} className="hover:bg-coffee-50/30 transition-colors">
                                        <td className="px-6 py-4 font-mono text-sm text-coffee-900">{slot.timeSlot}</td>
                                        <td className="px-6 py-4 text-right text-coffee-600">{slot.arrived}</td>
                                        <td className="px-6 py-4 text-right text-coffee-600">{slot.completed}</td>
                                        <td className={`px-6 py-4 text-right font-medium ${slot.avgWaitMinutes > 8 ? 'text-orange-600' : 'text-coffee-800'}`}>
                                            {Math.round(slot.avgWaitMinutes)} min
                                        </td>
                                        <td className="px-6 py-4 text-right text-coffee-800">{Math.round(slot.maxWaitMinutes)} min</td>
                                        <td className={`px-6 py-4 text-right font-bold ${slot.timeoutRatePercent > 10 ? 'text-red-600' : 'text-green-600'}`}>
                                            {Math.round(slot.timeoutRatePercent)}%
                                        </td>
                                        <td className={`px-6 py-4 text-right ${slot.fairnessViolations > 0 ? 'text-red-600 font-bold' : 'text-gray-400'}`}>
                                            {slot.fairnessViolations}
                                        </td>
                                        <td className="px-6 py-4 text-right text-coffee-800">
                                            <div className="flex items-center justify-end gap-2">
                                                <span className="text-xs">{Math.round(slot.utilizationPercent)}%</span>
                                                <div className="w-16 h-2 bg-gray-100 rounded-full overflow-hidden">
                                                    <div className={`h-full rounded-full ${slot.utilizationPercent > 90 ? 'bg-red-500' : 'bg-coffee-500'}`} style={{ width: `${slot.utilizationPercent}%` }}></div>
                                                </div>
                                            </div>
                                        </td>
                                    </tr>
                                ))}
                            </tbody>
                        </table>
                    </div>
                </div>
            )}

            {/* Aggregated Chart (Kept as secondary reassurance) */}
            <div className="bg-white p-6 rounded-xl shadow-lg border border-coffee-100 mt-8 opacity-75 grayscale hover:grayscale-0 transition-all duration-500">
                <h3 className="text-lg font-bold text-coffee-900 mb-6 flex items-center gap-2">
                    Overview Chart (Secondary)
                </h3>
                <div className="h-64 w-full">
                    <ResponsiveContainer width="100%" height="100%">
                        <BarChart data={stats} margin={{ top: 20, right: 30, left: 20, bottom: 5 }}>
                            <CartesianGrid strokeDasharray="3 3" vertical={false} stroke="#f0e5d8" />
                            <XAxis dataKey="testCaseId" label={{ value: 'Test Case ID', position: 'insideBottom', offset: -5 }} />
                            <YAxis label={{ value: 'Avg Wait (min)', angle: -90, position: 'insideLeft' }} />
                            <Tooltip
                                contentStyle={{ backgroundColor: '#fff', borderRadius: '8px', border: '1px solid #e5e7eb' }}
                            />
                            <Bar dataKey="averageWaitingTimeMinutes" fill="#8c6b5d" radius={[4, 4, 0, 0]} name="Avg Wait Time" />
                        </BarChart>
                    </ResponsiveContainer>
                </div>
            </div>
        </div>
    );
};

export default StatsPage;
