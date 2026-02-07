
# ☕ Bean & Brew – Smart Coffee Shop Queue System

## 📌 Project Overview

Bean & Brew is a **smart coffee shop order scheduling system** designed to handle heavy customer rush efficiently.
The system replaces traditional FIFO (First-Come-First-Serve) with a **dynamic priority-based queuing algorithm** to reduce customer wait times, balance barista workload, and improve overall service quality.

This project is built as a **Java Full Stack application** using **Spring Boot (Backend)** and **React + Vite (Frontend)**.

---

## 🎯 Business Problem (Problem 2)

During peak hours (7:00 AM – 10:00 AM), the café receives **200–300 customers** with only **3 baristas** available.

Issues with FIFO:

* Simple drinks wait behind complex drinks
* Long average waiting times
* Poor customer experience

### Goal

Design a system that:

* Minimizes **average waiting time**
* Ensures **no customer waits more than 10 minutes**
* Balances load among baristas
* Handles real customer psychology fairly

---

## ☕ Menu & Preparation Time

| Drink Type        | Prep Time |
| ----------------- | --------- |
| Cold Brew         | 1 min     |
| Espresso          | 2 min     |
| Americano         | 2 min     |
| Cappuccino        | 4 min     |
| Latte             | 4 min     |
| Specialty (Mocha) | 6 min     |

---

## 👨‍🍳 System Constraints

* **Only 3 baristas** (fixed)
* One barista handles **only one order at a time**
* Orders cannot be split
* **Hard Rule:** No order waits more than **10 minutes**
* **Soft Rule:** Minimize average wait time

---

## 🧠 Solution Approach

### 🔹 Dynamic Priority Queue (Smart Scheduling)

Orders are assigned using a **priority score** instead of FIFO.

#### Priority Factors:

* Waiting time (longer wait → higher priority)
* Drink preparation time (short drinks improve throughput)
* Urgency (near timeout)
* Emergency handling

---

## 🚨 Emergency Handling

* If an order waits **more than 8 minutes**:

  * Priority score gets a **+50 emergency boost**
* If an order approaches **10 minutes**:

  * It is force-assigned to the next available barista
* Any scenario that cannot keep **average wait < 10 minutes** is rejected

---

## 📊 Analytics & Simulation Module

### Purpose

Allows faculty or evaluator to **verify system correctness** using custom inputs.

### Features

* Custom simulation inputs:

  * Number of orders
  * Time window
  * Drink selection and quantity
* System calculates:

  * Average wait time
  * Maximum wait time
  * Emergency boost count
  * Barista workload
  * Drink-wise quantity table
* Displays **order-level timeline** with timestamps

---

## 📈 Stats Tracked

### Summary Metrics

* Average wait time
* Maximum wait time
* Total orders
* Emergency triggers

### Barista Stats

* Orders handled per barista
* Total prep time
* Drink mix handled

### Order Timeline

* Order ID
* Drink name
* Arrival time
* Assigned barista
* Start & completion time
* Wait time
* Status (Good / Emergency)

---

## 🏗️ Project Architecture

### Backend (Spring Boot)

* **AssignmentStrategy** – Core coffee assignment logic
* **PriorityService** – Priority score calculation
* **BaristaScheduler** – Executes live scheduling
* **SimulationService** – Runs simulations for analytics
* **StatsController** – Exposes analytics APIs

### Frontend (React + Vite)

* Login & Signup (Spring Security)
* Order placement UI
* Live order status
* Analytics & Simulation dashboard
* Custom input checker for evaluation

---

## 🧪 Why This Project Is Strong

* Solves a **real-world operations problem**
* Strictly enforces business constraints
* Transparent decision-making (not black-box)
* Demonstrates improvement over FIFO
* Fully verifiable via custom simulation inputs

---

## ✅ Key Takeaway

> Bean & Brew proves that a priority-based scheduling system can significantly reduce waiting time and improve fairness using limited resources, even under heavy load.

---
