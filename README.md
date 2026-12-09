# Chicken Farm EDF Simulation 

A multi-threaded Java simulation modeling a chicken farm with **10 chickens** and **3 feeders** over **90 seconds** (1-second simulation steps) using **Earliest Deadline First (EDF)** scheduling with preemption.

![Arayuz](screenshot.png)

## Overview
- **Entities & Resources:** 10 chickens competing for 3 shared feeders.
- **Lifecycle States:** `TOK` (fed), `ACIKTI` (hungry), `YIYOR` (eating), and `OLU` (dead when hunger time reaches 0; removed from active pool while simulation continues).
- **EDF & Preemption:** Priorities are driven dynamically by earliest absolute deadline. A hungry chicken can preempt an eating chicken when its deadline is at least 3 seconds earlier (`PREEMPT_ADVANTAGE = 3`), with partial fullness granted for time already eaten.
- **Concurrency & UI:** Uses `ReentrantLock` and `Condition` for thread-safe queue/feeder synchronization, alongside a GUI displaying chicken status cards and a real-time saturation chart.

## Project Structure (`src/`)
- `App.java` / `Main.java` — Entry point
- `SimulationController.java` — Step-by-step simulation clock and flow
- `FeederMonitor.java` — EDF selection, preemption, and lock/condition coordination
- `SimulationFrame.java` — Status cards and simulation controls
- `SaturationChartPanel.java` — Real-time saturation/hunger visualization

## How to Run
```bash
javac -d out src/*.java
java -cp out App
