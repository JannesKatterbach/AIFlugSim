/*
 * Diese Klasse wurde mithilfe von ClaudeCode an die finale Programmstruktur angepasst. 
 * Dabei wurde die Anweisung gegeben, so wenig wie möglich am ursprünglichen Algorithmus zu verändern 
 * und nur die nötigen Kompatibilitätsanpassungen vorzunehmen (z.B. geänderte Basisklasse, aktualisierte Simulator-Schnittstelle). 
 * Die Lernlogik selbst ist unverändert.
 */

import java.util.*;
import GLOOP.*;

public class EigenesRL4 extends Lernen {

    private final int maxEpisodenSchritte = 1000;
    private double modRate = 0.04;
    private double basisSchrittweite = 0.05;
    private double schrittweite = 0.05;
    private int nRuns = 5;

    public int iterationen = 0;
    public double gesamtFitness = 0;
    private int stagnationsZaehler = 0;
    private double aktuelleVersuchSumme = 0;
    private int versuchZaehler = 0;
    private int letzterScore = 0;

    // Für die progressive Distanz-Belohnung
    private double letzteDistanz = 0;

    private boolean optimierungAktiv = false;
    private double aktuelleRichtung = 1.0;

    private List<int[]> gewichtIndizes = new ArrayList<>();
    private List<int[]> biasIndizes = new ArrayList<>();
    private List<Double> gewichtAenderungen = new ArrayList<>();
    private List<Double> biasAenderungen = new ArrayList<>();

    public EigenesRL4(NeuronalesNetz pNetz, FlugsimulatorKern pSimulator) {
        super(pNetz, pSimulator);
        this.letzteDistanz = pSimulator.gibDistanzZumZiel();
    }

    @Override
    public void trainiere() {
        iterationen++;
        List<Double> output = netz.getLetzteAusgabe();

        // Progressive Belohnung (Distanz)
        double aktuelleDistanz = simulator.gibDistanzZumZiel();
        double distanzDiff = letzteDistanz - aktuelleDistanz;
        gesamtFitness += distanzDiff * 5.0;
        letzteDistanz = aktuelleDistanz;

        // Ziel-Bonus
        int aktuellerScore = simulator.getScore();
        if (aktuellerScore > letzterScore) {
            gesamtFitness += 50000.0;
            letzterScore = aktuellerScore;
            System.out.println("ZIEL ERREICHT! Bonus vergeben.");
        }

        // Belohnung für Schub
        gesamtFitness += 10 * (output.get(0) - 0.5);

        // Bestrafung für Drehen (Unruhe/Zittern)
        double drehInputs = Math.abs(output.get(1) - 0.5)
            + Math.abs(output.get(2) - 0.5);
        gesamtFitness -= drehInputs * 3.0;

        // Crash-Logik (Grenzprüfung)
        GLVektor pos = simulator.getPosition();
        if (Math.abs(pos.x) >= simulator.weltgrenze
            || pos.y <= 1.0
            || pos.y >= simulator.weltgrenze
            || Math.abs(pos.z) >= simulator.weltgrenze) {
            gesamtFitness -= 5000.0;
            iterationen = maxEpisodenSchritte;
            System.out.println("CRASH: Bestrafung angewendet.");
        }

        // Episoden-Ende & Lernen
        if (iterationen >= maxEpisodenSchritte) {
            aktuelleVersuchSumme += bewerte(netz);
            versuchZaehler++;

            if (versuchZaehler >= nRuns) {
                anpassen(aktuelleVersuchSumme / nRuns);
                aktuelleVersuchSumme = 0;
                versuchZaehler = 0;
            }
            resetEpisode();
        }
    }

    private void resetEpisode() {
        iterationen = 0;
        gesamtFitness = 0;
        letzterScore = 0;
        resetteSimulator();
        letzteDistanz = simulator.gibDistanzZumZiel();
    }

    private void anpassen(double aktuelleFitness) {
        if (!optimierungAktiv) {
            besteFitness = aktuelleFitness;
            waehleZufaelligeModifikationen();
            aktuelleRichtung = Math.random() > 0.5 ? 1.0 : -1.0;
            anwenden(aktuelleRichtung);
            optimierungAktiv = true;
        } else {
            if (aktuelleFitness > besteFitness) {
                besteFitness = aktuelleFitness;
                stagnationsZaehler = 0;
                schrittweite = basisSchrittweite;
                System.out.println("Verbesserung gefunden! Fitness: " + (int) besteFitness);
            } else {
                anwenden(-aktuelleRichtung);
                stagnationsZaehler++;
                if (stagnationsZaehler > 5) {
                    schrittweite = Math.min(schrittweite * 1.2, 0.5);
                }
            }
            optimierungAktiv = false;
        }
    }

    // Folgende Methode komplett von ClaudeCode geschrieben
    private void waehleZufaelligeModifikationen() {
        gewichtIndizes.clear();
        biasIndizes.clear();
        gewichtAenderungen.clear();
        biasAenderungen.clear();
        List<Schicht> schichten = netz.getSchichten();

        for (int s = 0; s < schichten.size(); s++) {
            Schicht schicht = schichten.get(s);
            for (int i = 0; i < schicht.getNeuronenAnzahl(); i++) {
                if (Math.random() < modRate) {
                    biasIndizes.add(new int[]{s, i});
                    biasAenderungen.add((Math.random() * 2 - 1) * schrittweite);
                }
                for (int j = 0; j < schicht.getEingabeGroesse(); j++) {
                    if (Math.random() < modRate) {
                        gewichtIndizes.add(new int[]{s, i, j});
                        gewichtAenderungen.add((Math.random() * 2 - 1) * schrittweite);
                    }
                }
            }
        }
    }

    private void anwenden(double richtung) {
        List<Schicht> schichten = netz.getSchichten();

        // Biases anpassen
        for (int i = 0; i < biasIndizes.size(); i++) {
            int schichtNr = biasIndizes.get(i)[0];
            int neuronNr = biasIndizes.get(i)[1];
            schichten.get(schichtNr).getBiases()[neuronNr] += biasAenderungen.get(i) * richtung;
        }

        // Gewichte anpassen
        for (int i = 0; i < gewichtIndizes.size(); i++) {
            int schichtNr = gewichtIndizes.get(i)[0];
            int neuronNr = gewichtIndizes.get(i)[1];
            int gewichtNr = gewichtIndizes.get(i)[2];
            schichten.get(schichtNr).getGewichte()[neuronNr][gewichtNr] += gewichtAenderungen.get(i) * richtung;
        }
    }

    protected double bewerte(NeuronalesNetz netz) {
        return gesamtFitness;
    }
}