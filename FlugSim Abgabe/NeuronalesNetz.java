import java.util.*;

public class NeuronalesNetz {

    private List<Schicht> schichten;
    private int eingabeNeuronen;
    private List<Double> letzteAusgabe;

    public NeuronalesNetz(List<Integer> struktur) {
        schichten = new ArrayList<>();
        eingabeNeuronen = struktur.get(0);

        // Startet bei 1, da die Eingabeschicht keine input Neuronen hat
        for (int i = 1; i < struktur.size(); i++) {
            int eingabeGroesse = struktur.get(i - 1);
            int ausgabeGroesse = struktur.get(i);
            schichten.add(new Schicht(eingabeGroesse, ausgabeGroesse));
        }
    }

    public List<Double> berechneAusgabe(List<Double> eingaben) {
        double[] aktuelleWerte = konvertiereZuArray(eingaben);

        for (Schicht schicht : schichten) {
            aktuelleWerte = schicht.berechneAusgabe(aktuelleWerte);
        }

        letzteAusgabe = konvertiereZuListe(aktuelleWerte);

        return letzteAusgabe;
    }

    public NeuronalesNetz kopiereNetz() {
        List<Integer> struktur = gibStruktur();
        NeuronalesNetz kopie = new NeuronalesNetz(struktur);

        for (int i = 0; i < schichten.size(); i++) {
            Schicht original = schichten.get(i);
            Schicht kopiertSchicht = kopie.getSchichten().get(i);

            kopiertSchicht.setGewichte(kopiereGewichte(original.getGewichte()));
            kopiertSchicht.setBiases(kopiereBiases(original.getBiases()));
        }

        return kopie;
    }

    private List<Integer> gibStruktur() {
        List<Integer> struktur = new ArrayList<>();
        struktur.add(eingabeNeuronen);

        for (Schicht schicht : schichten) {
            struktur.add(schicht.getNeuronenAnzahl());
        }

        return struktur;
    }

    private double[][] kopiereGewichte(double[][] original) {
        double[][] kopie = new double[original.length][];

        for (int i = 0; i < original.length; i++) {
            kopie[i] = original[i].clone();
        }

        return kopie;
    }

    private double[] kopiereBiases(double[] original) {
        return original.clone();
    }

    public List<Double> getLetzteAusgabe() {
        return letzteAusgabe;
    }

    private double[] konvertiereZuArray(List<Double> liste) {
        double[] array = new double[liste.size()];

        for (int i = 0; i < liste.size(); i++) {
            array[i] = liste.get(i);
        }

        return array;
    }

    private List<Double> konvertiereZuListe(double[] array) {
        List<Double> liste = new ArrayList<>();

        for (double wert : array) {
            liste.add(wert);
        }

        return liste;
    }

    public List<Schicht> getSchichten() {
        return schichten;
    }

    public int getEingabeNeuronen() {
        return eingabeNeuronen;
    }

    public int getAusgabeNeuronen() {
        if (schichten.isEmpty()) {
            return 0;
        }
        return schichten.get(schichten.size() - 1).getNeuronenAnzahl();
    }

}
