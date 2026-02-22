
public class Schicht {

    private int eingabeGroesse;
    private int neuronenAnzahl;
    private double[][] gewichte;
    private double[] biases;

    private double gewichtRange = 0.5;
    private double biasRange = 3.0;

    public Schicht(int pEingabe, int pAnzahl) {
        eingabeGroesse = pEingabe;
        neuronenAnzahl = pAnzahl;
        gewichte = new double[pAnzahl][pEingabe];
        biases = new double[pAnzahl];

        initialisiere();
    }

    private void initialisiere() {
        for (int i = 0; i < neuronenAnzahl; i++) {

            biases[i] = Math.random() * biasRange - biasRange / 2;
            
            for (int j = 0; j < eingabeGroesse; j++) {
                gewichte[i][j] = Math.random() * gewichtRange - gewichtRange / 2;
            }
        }
    }

    public double[] berechneAusgabe(double[] inputs) {
        /*
         * Für jedes Neuron:
         * 1. Berechne gewichtete Summe aller Eingaben + Bias
         * 2. Wende Sigmoid an
         */
        
        double[] outputs = new double[neuronenAnzahl];

        for (int i = 0; i < neuronenAnzahl; i++) {
            double summe = biases[i];

            for (int j = 0; j < eingabeGroesse; j++) {
                summe += gewichte[i][j] * inputs[j];
            }

            outputs[i] = sigmoid(summe);
        }

        return outputs;
    }

    private double sigmoid(double x) {
        return 1.0 / (1.0 + Math.exp(-x));
    }

    public double[][] getGewichte() {
        return gewichte;
    }

    public double[] getBiases() {
        return biases;
    }

    public int getNeuronenAnzahl() {
        return neuronenAnzahl;
    }

    public int getEingabeGroesse() {
        return eingabeGroesse;
    }

    public void setGewichte(double[][] pGewichte) {
        gewichte = pGewichte;
    }

    public void setBiases(double[] pBiases) {
        biases = pBiases;
    }
}
