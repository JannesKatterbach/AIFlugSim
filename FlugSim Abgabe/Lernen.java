import java.util.*;

public abstract class Lernen {

    protected NeuronalesNetz netz;
    protected FlugsimulatorKern simulator;
    protected double besteFitness;
    protected int iteration;
    protected int maxIterationen;

    public Lernen(NeuronalesNetz pNetz, FlugsimulatorKern pSimulator) {
        netz = pNetz;
        simulator = pSimulator;
        besteFitness = 0.0;
        iteration = 0;
        maxIterationen = 1000;
    }

    public abstract void trainiere();

    protected abstract double bewerte(NeuronalesNetz netz);

    protected void resetteSimulator() {
        simulator.reset();
    }

    public void zeigeStatistik() {
        System.out.printf("Iteration %d/%d | Beste Fitness: %.2f", 
            iteration, maxIterationen, besteFitness);
        System.out.println("");
    }

    public double gibBesteFitness() {
        return besteFitness;
    }

    public int gibIteration() {
        return iteration;
    }

    public int gibMaxIterationen() {
        return maxIterationen;
    }

    public void setzeMaxIterationen(int max) {
        maxIterationen = max;
    }
}
