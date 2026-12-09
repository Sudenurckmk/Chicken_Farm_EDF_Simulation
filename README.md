# Chicken Farm EDF Simulation (Scenario 1)

A Java simulation modeling a chicken farm with 10 chickens and 3 feeders over 90 seconds using Earliest Deadline First (EDF) scheduling with preemption.

## Features
- States: TOK, ACIKTI, YIYOR, OLU
- Dynamic EDF priority based on absolute deadline
- Preemption with a 3-second deadline advantage and partial fullness gain
- Thread synchronization with ReentrantLock and Condition
- GUI cards and saturation chart

## Run
javac -d out src/*.java
java -cp out App
