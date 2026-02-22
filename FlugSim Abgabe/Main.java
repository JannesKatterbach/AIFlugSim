import GLOOP.*;
import java.util.*;
import java.io.*;

class Main {
    private GLTastatur tastatur;
    private FlugsimulatorKern simulator;
    private NeuronalesNetz ki;
    private SpeicherVerwaltung speicher;
    private PopulationsLernen lernAlgorithmus;

    private String dateiname;
    private boolean renderingAktiv = true;
    private int delayConfig = 1;
    private boolean trainingAktiv;
    private boolean rWurdeGedrueckt = false;
    public boolean userSteuerung = false;

    private int populationsGroesse = 20;
    private int anzahlBeste = 5;

    private double letzteAusgabeZeit = 0;
    private static final int updateInterval = 500;

    Main() throws IOException {
        tastatur = new GLTastatur();
        speicher = new SpeicherVerwaltung();

        konsoleMenue();

        simulator = new FlugsimulatorKern(renderingAktiv, userSteuerung);

        if (trainingAktiv) {
            lernAlgorithmus = new PopulationsLernen(ki, simulator, populationsGroesse, anzahlBeste);
            System.out.println("Trainingsmodus aktiviert");
        }
        System.out.println("");
        System.out.println("Simulation gestartet");
        System.out.println("Steuerung:");
        if (userSteuerung) {
            System.out.println("  W: Schub");
        }
        System.out.println("  R: Rendering Toggle");
        System.out.println("  ESC: Beenden");
        startLoop();
    }

    private void konsoleMenue() throws IOException {
        Scanner input = new Scanner(System.in);

        System.out.println("===KI FLUGSIMULATOR===");
        System.out.println("1 Vorhandene KI laden");
        System.out.println("2 Neue KI erstellen");
        System.out.println("3 Selber Fliegen");
        System.out.print("Wahl: ");

        int wahl = input.nextInt();

        if (wahl == 1) {
            ladeKI(input);
        } else if (wahl == 2) {
            erstelleNeueKI(input);
        } else if (wahl == 3){
            userSteuerung = true;
        }

        konfiguriere(input);
    }

    private void ladeKI(Scanner input) throws IOException {
        System.out.println("");
        System.out.print("Dateiname (Endet in .txt): ");
        dateiname = input.next();

        ki = speicher.netzLaden(dateiname);

        if (ki == null) {
            System.out.println("Fehler beim Laden! Programm wird beendet");
            Sys.beenden();
        }

        System.out.println("KI geladen.");
    }


    private void pruefeUeberschreiben(Scanner input) {
        File datei = new File(dateiname);
        if (datei.exists()) {
            System.out.print("Datei existiert Überschreiben? (1=Ja, 2=Nein): ");
            if (input.nextInt() != 1) {
                System.out.println("");
                System.out.println("Abbruch durch Nutzer.");
                Sys.beenden();
            }
        }
    }

    private void konfiguriere(Scanner input) {
        System.out.println("");
        System.out.println("--- Konfiguration ---");
        System.out.println("Rendering: Standardmäßig an (umschaltbar mit R)");

        System.out.print("Delay Modus (1=Mit Rendering 2=Imme 3=Nie): ");
        delayConfig = input.nextInt();

        if (!userSteuerung) {
            System.out.print("Modus (1=Ausführen 2=Trainieren): ");
            trainingAktiv = (input.nextInt() == 2);

            if (trainingAktiv) {
                System.out.println("");
                System.out.println("---Trainings-Konfiguration ---");
                System.out.print("Populationsgröße (Ideal: 100): ");
                populationsGroesse = input.nextInt();

                System.out.print("Anzahl beste KIs (Standard: 5): ");
                anzahlBeste = input.nextInt();
            }
        }
    }

    private List<Integer> macheListeStruktur(String struktur) {
        List<Integer> liste = new ArrayList<>();
        String[] teile = struktur.split(",");

        for (String teil : teile) {
            liste.add(Integer.parseInt(teil.trim()));
        }

        return liste;
    }

    private void startLoop() throws IOException {
        while (!tastatur.esc()) {
            verarbeiteEingabe();
            fuehreSimulationsschritt();

            if (sollStatusAusgeben()) {
                aktualisiereStatus();
            }

            wendeDelayAn();
        }

        beendeSimulation();
    }

    private void verarbeiteEingabe() {
        if (tastatur.istGedrueckt('r') || tastatur.istGedrueckt('R')) {
            if (!rWurdeGedrueckt) {
                renderingAktiv = !renderingAktiv;
                simulator.setRenderToggle(renderingAktiv);
                rWurdeGedrueckt = true;
                System.out.println("Rendering: " + (renderingAktiv ? "AN" : "AUS"));
            }
        } else {
            rWurdeGedrueckt = false;
        }
    }

    private void fuehreSimulationsschritt() {
        if (userSteuerung) {
            simulator.update();
        } else {
            double[] sensorDaten = simulator.gibDaten();
            List<Double> kiEingabe = konvertiereZuListe(sensorDaten);

            List<Double> output = ki.berechneAusgabe(kiEingabe);

            wendeKISteuerungAn(output);

            simulator.update();

            if (trainingAktiv) {
                lernAlgorithmus.trainiere();
            }
        }
    }

    private void erstelleNeueKI(Scanner input) throws IOException {
        System.out.println("");
        System.out.print("KI-Struktur (Z.b.:15,20,20,3 ; Muss 15 Eingabeneuronen und 3 Ausgabeneuronen haben): ");
        String strukturInput = input.next();

        ki = new NeuronalesNetz(macheListeStruktur(strukturInput));

        System.out.print("Dateiname zum Speichern: ");
        dateiname = input.next();

        pruefeUeberschreiben(input);

        speicher.netzSpeichern(ki, dateiname);
        System.out.println("Neue KI-Datei angelegt.");
    }

    private void wendeKISteuerungAn(List<Double> output) {
        simulator.setzeSchubVorwaerts(output.get(0));

        if (output.get(1) > 0.55) {
            simulator.dreheHoch();
        }

        if (output.get(1) < 0.45) {
            simulator.dreheRunter();
        }

        if (output.get(2) < 0.45) {
            simulator.dreheLinks();
        }

        if (output.get(2) > 0.55) {
            simulator.dreheRechts();
        }
    }

    private boolean sollStatusAusgeben() {
        return (System.currentTimeMillis() - letzteAusgabeZeit) >= updateInterval;
    }

    private void aktualisiereStatus() {

        if (!userSteuerung) {

            double[] sensorDaten = simulator.gibDaten();
            List<Double> output = ki.getLetzteAusgabe();

            if (trainingAktiv) {
                simulator.aktualisiereAnzeige(output, lernAlgorithmus.gibBesteFitness());
            } else {
                simulator.aktualisiereAnzeige(output, 0.0);
            }

            zeigeStatusInKonsole(sensorDaten, output);
        } else {
            simulator.aktualisiereAnzeigeUser();
        }

        letzteAusgabeZeit = System.currentTimeMillis();
    }

    //Methode von ClaudeCode geschrieben
    private void zeigeStatusInKonsole(double[] sensorDaten, List<Double> output) {
        System.out.println("\n" + "=".repeat(70));
        System.out.println("║                        KI STATUS MONITOR                          ║");
        System.out.println("=".repeat(70));

        double besteFitness = trainingAktiv ? lernAlgorithmus.gibBesteFitness() : 0.0;
        int iteration = trainingAktiv ? lernAlgorithmus.gibIteration() : 0;

        System.out.printf("║ Score: %3d  │  Beste Fitness: %8.2f  │  Generation: %4d      ║\n", 
            simulator.getScore(), besteFitness, iteration);

        System.out.println("=".repeat(70));

        // === ZIEL-INFORMATION ===
        double zielX = sensorDaten[0] * simulator.weltgrenze;
        double zielY = sensorDaten[1] * simulator.weltgrenze;
        double zielZ = sensorDaten[2] * simulator.weltgrenze;
        double distanz = Math.sqrt(zielX*zielX + zielY*zielY + zielZ*zielZ);

        // Normierte Richtung für Skalarprodukt
        double betrag = Math.max(distanz, 0.001);  // Division durch 0 vermeiden
        double zielRichtungX = zielX / betrag;
        double zielRichtungY = zielY / betrag;
        double zielRichtungZ = zielZ / betrag;

        // Skalarprodukt: Blickrichtung · Zielrichtung
        double skalarprodukt = sensorDaten[9] * zielRichtungX + 
            sensorDaten[10] * zielRichtungY + 
            sensorDaten[11] * zielRichtungZ;

        // Winkel berechnen
        double winkelRad = Math.acos(Math.max(-1.0, Math.min(1.0, skalarprodukt)));
        double winkelGrad = Math.toDegrees(winkelRad);

        System.out.println("┌─── NAVIGATION ───────────────────────────────────────────────────┐");
        System.out.printf("│ Distanz zum Ziel    : %8.1f m                                  │\n", distanz);
        System.out.printf("│ Ausrichtung         : %6.3f  (%s)                      │\n", 
            skalarprodukt, 
            skalarprodukt > 0.9 ? "✓ Sehr gut" : 
            skalarprodukt > 0.5 ? "○ OK" : 
            skalarprodukt > 0 ? "△ Schlecht" : "✗ Falsche Richtung");
        System.out.printf("│ Abweichung          : %6.1f°                                     │\n", winkelGrad);
        System.out.println("└──────────────────────────────────────────────────────────────────┘");

        // === FLUG-DATEN ===
        double vBetrag = Math.sqrt(
                Math.pow(sensorDaten[6] * simulator.maxGeschwindigkeit, 2) +
                Math.pow(sensorDaten[7] * simulator.maxGeschwindigkeit, 2) +
                Math.pow(sensorDaten[8] * simulator.maxGeschwindigkeit, 2)
            );

        System.out.println("┌─── FLUGDATEN ────────────────────────────────────────────────────┐");
        System.out.printf("│ Geschwindigkeit     : %6.1f m/s                                  │\n", vBetrag);
        System.out.printf("│ Position            : (%7.0f, %7.0f, %7.0f)              │\n",
            sensorDaten[12] * simulator.maxGeschwindigkeit,
            sensorDaten[13] * simulator.maxGeschwindigkeit,
            sensorDaten[14] * simulator.maxGeschwindigkeit);
        System.out.printf("│ Blickrichtung       : (%5.2f, %5.2f, %5.2f)                   │\n",
            sensorDaten[9], sensorDaten[10], sensorDaten[11]);
        System.out.println("└──────────────────────────────────────────────────────────────────┘");

        // === KI-STEUERUNG ===
        String vertikalAktion = output.get(1) > 0.6 ? "↑ HOCH" : 
            output.get(1) < 0.4 ? "↓ RUNTER" : "─ NEUTRAL";
        String horizontalAktion = output.get(2) > 0.6 ? "→ RECHTS" : 
            output.get(2) < 0.4 ? "← LINKS" : "─ NEUTRAL";

        System.out.println("┌─── KI-STEUERUNG ─────────────────────────────────────────────────┐");
        System.out.printf("│ Schub               : %5.1f%%  ", output.get(0) * 100);

        // Schub-Balken
        int schubBalken = (int)(output.get(0) * 20);
        System.out.print("[");
        for (int i = 0; i < 20; i++) {
            System.out.print(i < schubBalken ? "█" : "░");
        }
        System.out.println("]       │");

        System.out.printf("│ Vertikal            : %5.1f%%  %-10s                      │\n",
            output.get(1) * 100, vertikalAktion);
        System.out.printf("│ Horizontal          : %5.1f%%  %-10s                      │\n",
            output.get(2) * 100, horizontalAktion);
        System.out.println("└──────────────────────────────────────────────────────────────────┘");

        System.out.println("=".repeat(70) + "\n");
    }

    private List<Double> konvertiereZuListe(double[] array) {
        List<Double> liste = new ArrayList<>();
        for (double wert : array) {
            liste.add(wert);
        }
        return liste;
    }

    private void wendeDelayAn() {
        boolean sollWarten = (delayConfig == 1 && renderingAktiv) || delayConfig == 2;

        if (sollWarten) {
            Sys.warte(15);
        }
    }

    private void beendeSimulation() throws IOException {
        System.out.println("");
        System.out.println("ESC gedrückt. Wird beendet");

        if (trainingAktiv) {
            System.out.println("Speichere beste KI in: " + dateiname);

            NeuronalesNetz besteKI = lernAlgorithmus.gibBesteKI();

            speicher.netzSpeichern(besteKI, dateiname);

            System.out.printf("Beste erreichte Fitness: %.2f\n", 
                lernAlgorithmus.gibBesteFitness());
            System.out.printf("Trainierte Generationen: %d\n", 
                lernAlgorithmus.gibIteration());
        }

        Sys.beenden();
    }
}