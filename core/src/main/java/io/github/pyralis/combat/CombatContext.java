package io.github.pyralis.combat;

public class CombatContext {
    private float simulationTime; // Thời gian mô phỏng hiện tại của phòng

    public CombatContext(float simulationTime) {
        this.simulationTime = simulationTime;
    }

    public float getSimulationTime() {
        return simulationTime;
    }
}
