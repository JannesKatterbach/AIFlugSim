import GLOOP.*;
import java.util.*;
import java.io.*;

public class PopulationsLernen extends Lernen {

    // Populations-Parameter
    private int populationsGroesse;
    private int anzahlBeste;
    private List<KIKandidat> population;
    private int aktuellerKandidat;

    // Mutations-Parameter
    private double mutationsRate = 0.1;
    private double mutationsStaerke = 0.3;   // Max Änderung

    // Evaluations-Parameter
    private int evaluationsSchritte = 1000000;

    private int aktuellerSchritt;
    private double deathTurn = -0.8; // Wenn Skalarprodukt kleiner als das, dann kill

    private NeuronalesNetz besteKI;

    private class KIKandidat{
        NeuronalesNetz netz;
        double fitnessKanidat;
        boolean evaluiert;

        KIKandidat(NeuronalesNetz pNetz) {
            netz = pNetz;
            fitnessKanidat = 0.0;
            evaluiert = false;
        }
    }

    public PopulationsLernen(NeuronalesNetz startNetz, FlugsimulatorKern pSimulator, int pPopulationsGroesse, int pAnzahlBeste) {
        super(startNetz, pSimulator);

        populationsGroesse = pPopulationsGroesse;
        anzahlBeste = Math.min(pAnzahlBeste, pPopulationsGroesse / 2);
        aktuellerKandidat = 0;
        aktuellerSchritt = 0;

        besteKI = startNetz.kopiereNetz();

        System.out.println("");
        System.out.println("=== POPULATIONS-LERNEN ===");
        System.out.println("Populationsgröße: " + populationsGroesse);
        System.out.println("Beste behalten: " + anzahlBeste);
        System.out.println("Mutationsrate: " + (mutationsRate * 100) + "%");
        System.out.println("Evaluierungsschritte: " + evaluationsSchritte);
        System.out.println("==========================");
        System.out.println("");

        initializePopulation(startNetz);
    }

    private void initializePopulation(NeuronalesNetz startNetz) {
        population = new ArrayList<>();
        population.add(new KIKandidat(startNetz));

        for (int i = 1; i < populationsGroesse; i++) {
            NeuronalesNetz variante = startNetz.kopiereNetz();
            mutiereNetz(variante, mutationsRate * 2);
            population.add(new KIKandidat(variante));
        }

        System.out.println("Initialisiert mit " + populationsGroesse + " Kandidaten");
    }

    public void trainiere() {
        KIKandidat aktuelleKI = population.get(aktuellerKandidat);

        if (aktuellerSchritt == 0) {
            kopierenNetzParameter(aktuelleKI.netz, netz);
            resetteSimulator();
        }

        aktuellerSchritt++;

        if(true && aktuellerSchritt > 300){
            GLVektor blick = simulator.getBlickRichtung();

            double[] daten = simulator.gibDaten();
            GLVektor zielVektor = new GLVektor(
                    daten[0] * simulator.weltgrenze,
                    daten[1] * simulator.weltgrenze,
                    daten[2] * simulator.weltgrenze);

            GLVektor zielRichtung = new GLVektor(zielVektor);
            zielRichtung.normiere();

            double ausrichtung = blick.x * zielRichtung.x + 
                blick.y * zielRichtung.y + 
                blick.z * zielRichtung.z;

            if(ausrichtung< deathTurn){
                aktuellerSchritt = evaluationsSchritte;
            }
        }

        if (aktuellerSchritt >= evaluationsSchritte) {
            aktuelleKI.fitnessKanidat = bewerte(aktuelleKI.netz);
            aktuelleKI.evaluiert = true;

            // Prüfe ob neues Bestes gefunden
            if (aktuelleKI.fitnessKanidat > besteFitness) {
                besteFitness = aktuelleKI.fitnessKanidat;
                besteKI = aktuelleKI.netz.kopiereNetz();
                kopierenNetzParameter(besteKI, netz); // Speichere beste in netz

                System.out.printf("Neue Best Fitness: Generation %d, Kandidat %d: Fitness %.2f!\n", 
                    iteration, aktuellerKandidat, besteFitness);
            }

            // Nächster
            aktuellerSchritt = 0;
            aktuellerKandidat++;

            if (aktuellerKandidat >= populationsGroesse) {
                neueGeneration();
                aktuellerKandidat = 0;
                iteration++;

                zeigeGenerationsStatistik();
            }
        }
        passMutationsRateAn();
    }

    protected double bewerte(NeuronalesNetz netz) {
        int score = simulator.getScore();

        // Daten holen
        GLVektor blick = simulator.getBlickRichtung();
        double[] daten = simulator.gibDaten();

        // Ziel wiederholen
        GLVektor zielVektor = new GLVektor(
                daten[0] * simulator.weltgrenze,
                daten[1] * simulator.weltgrenze,
                daten[2] * simulator.weltgrenze
            );

        GLVektor naechstesZielVektor = new GLVektor(
                daten[3] * simulator.weltgrenze,
                daten[4] * simulator.weltgrenze,
                daten[5] * simulator.weltgrenze
            );

        // Distanzen berechnen
        double distanz = zielVektor.gibBetrag();
        double naechsteDistanz = naechstesZielVektor.gibBetrag();

        // normieren für Skalarprodukt
        GLVektor zielRichtung = new GLVektor(zielVektor);
        zielRichtung.normiere();

        GLVektor naechsteRichtung = new GLVektor(naechstesZielVektor);
        naechsteRichtung.normiere();

        // +1 = perfekt ausgerichtet
        // 0 = 90° daneben
        // -1 = total falsche Richtung

        double ausrichtung = blick.x * zielRichtung.x + 
            blick.y * zielRichtung.y + 
            blick.z * zielRichtung.z;

        double ausrichtungNaechstes = blick.x * naechsteRichtung.x + 
            blick.y * naechsteRichtung.y + 
            blick.z * naechsteRichtung.z;

        double gesamtAusrichtung = 0.7 * ausrichtung + 0.3 * ausrichtungNaechstes;

        double zielBonus = Math.pow(score, 1.5) * 2000;

        double ausrichtungsBonus = (gesamtAusrichtung) * 400;

        double distanzStrafe = distanz * 0.08;

        double geschwindigkeit = simulator.getGeschwindigkeit().gibBetrag();
        double geschwindigkeitsBonus = 0;
        if (ausrichtung > 0.5) {  // Nur belohnen wenn richtig ausgerichtet
            geschwindigkeitsBonus = geschwindigkeit * 7;
        }

        double fitness = zielBonus + ausrichtungsBonus /*+ geschwindigkeitsBonus*/ - distanzStrafe;

        return fitness;
    }

    private void neueGeneration() {
        // Sortiere Population nach Fitness
        sortierePopulation();

        List<KIKandidat> elite = new ArrayList<>();
        for (int i = 0; i < anzahlBeste; i++) {
            elite.add(population.get(i));
        }

        List<KIKandidat> neuePopulation = new ArrayList<>();

        // Elite übernehmen
        for (KIKandidat eliteKI : elite) {
            neuePopulation.add(new KIKandidat(eliteKI.netz.kopiereNetz()));
        }

        // Rest füllen
        while (neuePopulation.size() < populationsGroesse) {
            KIKandidat eltern1 = elite.get((int)(Math.random() * elite.size()));
            KIKandidat eltern2 = elite.get((int)(Math.random() * elite.size()));

            NeuronalesNetz kind = crossover(eltern1.netz, eltern2.netz);

            mutiereNetz(kind, mutationsRate);

            neuePopulation.add(new KIKandidat(kind));
        }

        population = neuePopulation;
    }

    private NeuronalesNetz crossover(NeuronalesNetz netz1, NeuronalesNetz netz2) {
        NeuronalesNetz kind = netz1.kopiereNetz();

        // Fuer jede Schicht
        for (int s = 0; s < kind.getSchichten().size(); s++) {
            Schicht schicht = kind.getSchichten().get(s);
            Schicht schicht2 = netz2.getSchichten().get(s);

            // Fuer jedes Neuron
            for (int i = 0; i < schicht.getNeuronenAnzahl(); i++) {
                // 50% Chance: Bias von Eltern2
                if (Math.random() < 0.5) {
                    schicht.getBiases()[i] = schicht2.getBiases()[i];
                }

                // Fuer jedes Gewicht
                for (int j = 0; j < schicht.getEingabeGroesse(); j++) {
                    if (Math.random() < 0.5) {
                        schicht.getGewichte()[i][j] = schicht2.getGewichte()[i][j];
                    }
                }
            }
        }

        return kind;
    }

    private void kopierenNetzParameter(NeuronalesNetz quelle, NeuronalesNetz ziel) {
        for (int s = 0; s < quelle.getSchichten().size(); s++) {
            Schicht quelleSchicht = quelle.getSchichten().get(s);
            Schicht zielSchicht = ziel.getSchichten().get(s);

            // Kopiere Biases
            for (int i = 0; i < quelleSchicht.getNeuronenAnzahl(); i++) {
                zielSchicht.getBiases()[i] = quelleSchicht.getBiases()[i];
            }

            // Kopiere Gewichte
            for (int i = 0; i < quelleSchicht.getNeuronenAnzahl(); i++) {
                for (int j = 0; j < quelleSchicht.getEingabeGroesse(); j++) {
                    zielSchicht.getGewichte()[i][j] = quelleSchicht.getGewichte()[i][j];
                }
            }
        }
    }

    private void sortierePopulation() {
        for (int i = 0; i < population.size() - 1; i++) {
            for (int j = 0; j < population.size() - 1 - i; j++) {
                if (population.get(j).fitnessKanidat < population.get(j + 1).fitnessKanidat) {
                    KIKandidat temp = population.get(j);
                    population.set(j, population.get(j + 1));
                    population.set(j + 1, temp);
                }
            }
        }
    }

    // Methode von ClaudeCode geschrieben
    private void zeigeGenerationsStatistik() {
        double durchschnitt = 0;
        double beste = population.get(0).fitnessKanidat;
        double schlechteste = population.get(populationsGroesse - 1).fitnessKanidat;

        for (KIKandidat k : population) {
            durchschnitt += k.fitnessKanidat;
        }
        durchschnitt /= populationsGroesse;

        System.out.println("\n" + "=".repeat(60));
        System.out.printf("GENERATION %d ABGESCHLOSSEN\n", iteration);
        System.out.println("=".repeat(60));
        System.out.printf("Beste Fitness:         %.2f\n", beste);
        System.out.printf("Durchschnitt:          %.2f\n", durchschnitt);
        System.out.printf("Schlechteste:          %.2f\n", schlechteste);
        System.out.printf("All-Time Best:         %.2f\n", besteFitness);
        System.out.println("=".repeat(60) + "\n");
    }

    private void mutiereNetz(NeuronalesNetz netz, double rate) {
        // Fuer jede Schicht
        for (Schicht schicht : netz.getSchichten()) {
            // Mutiere Biases
            for (int i = 0; i < schicht.getNeuronenAnzahl(); i++) {
                if (Math.random() < rate) {
                    schicht.getBiases()[i] += (Math.random() * 2 - 1) * mutationsStaerke;
                }
            }

            // Fuer jedes Neuron
            for (int i = 0; i < schicht.getNeuronenAnzahl(); i++) {
                // Fuer jedes Gewicht
                for (int j = 0; j < schicht.getEingabeGroesse(); j++) {
                    if (Math.random() < rate) {
                        double mutation = (Math.random() * 2 - 1) * mutationsStaerke;
                        schicht.getGewichte()[i][j] += mutation;
                    }
                }
            }
        }
    }

    public NeuronalesNetz gibBesteKI() {
        return besteKI;
    }

    protected boolean akzeptiereVariante(double neueFitness) {
        return neueFitness > besteFitness;
    }

    public void setzeMutationsStaerke(double staerke) {
        mutationsStaerke = staerke;
    }

    public void setzeEvaluationsSchritte(int schritte) {
        evaluationsSchritte = schritte;
    }

    public void zeigeStatistik() {
        System.out.printf("Gen: %d | Kandidat: %d/%d | Schritt: %d/%d | Best: %.2f",
            iteration, aktuellerKandidat + 1, populationsGroesse, 
            aktuellerSchritt, evaluationsSchritte, besteFitness);
        System.out.println("");
    }

    private void passMutationsRateAn() {
        if (iteration > 10 && besteFitness < 2000) {
            mutationsRate = 0.15;
        } else if (besteFitness > 15000) {
            mutationsRate = 0.02;
        }
    }

    public void setzeMutationsRate(double rate) {
        mutationsRate = rate;
    }
}
