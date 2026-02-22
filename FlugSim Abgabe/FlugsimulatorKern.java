import GLOOP.*;
import java.util.*;
import java.io.*;

class FlugsimulatorKern {
    private boolean renderToggle;
    private boolean userSteuerung;
    private GLSchwenkkamera kamera;
    private GLTastatur tastatur;
    private GLLicht licht;
    private GLBoden boden;
    private GLTafel tafel;
    private GLKugel zielKugel;
    private Queue<GLKugel> zielKugeln = new LinkedList<>();
    private Queue<GLVektor> zielPfadPositionen = new LinkedList<>();
    private double generationsWert = 0;
    private double pfadZufallSeed = 0;

    private GLVektor position;
    private GLVektor geschwindigkeit;
    private GLVektor blickRichtung;
    private GLVektor zielPosition;
    private GLVektor naechstesZielPosition;
    private GLVektor letzterRechtsVektor;

    private int score;
    private double schubVorwaerts;

    private double reibung = 0.9;
    private double drehwinkel = 0.5;
    public double maxGeschwindigkeit = 20.0;
    private double maxGeschwindigkeitMitSchub = maxGeschwindigkeit * 2.0;

    public double weltgrenze = 30000;
    private double minHoehe = 1.0;
    private double startX = 0;
    private double startY = weltgrenze/2;
    private double startZ = 0;
    private double zielRadius = 50.0;
    private double blickpunktDistanz = 100.0;
    private double textGroesse = 10.0;
    public double festeDistanz = 1000.0;

    FlugsimulatorKern(boolean renderingAktiv, boolean pUserSteuerung) {
        userSteuerung = pUserSteuerung;

        if (userSteuerung) {
            tastatur = new GLTastatur();
        }

        initialisiereSzene();
        setRenderToggle(renderingAktiv);
        reset();
    }

    private void initialisiereSzene() {
        kamera = new GLSchwenkkamera();
        kamera.zeigeAchsen(true);

        tafel = new GLTafel(50, 230, -100, 150, 15);
        tafel.setzeKamerafixierung(true);
        tafel.setzeAutodrehung(true);
        tafel.setzeFarbe(0.9, 0.9, 0.9);
        tafel.setzeTextfarbe(0.0, 0.0, 0.0);
        tafel.setzeBeleuchtung(false);

        licht = new GLLicht();
        boden = new GLBoden("Gras.jpg");
    }

    void update() {
        if (userSteuerung) {
            verarbeiteUserInput();
        }

        blickRichtung.normiere();

        pruefeZielErreicht();
        bewegeFlugzeug();
        pruefeGrenzen();
        aktualisiereKamera();
    }

    private void verarbeiteUserInput() {
        if (tastatur.istGedrueckt('w') || tastatur.istGedrueckt('W')) {
            schubVorwaerts = 1.0;
        } else {
            schubVorwaerts = 0.0;
        }

        if(tastatur.oben()) { dreheHoch(); }
        else if(tastatur.unten()) { dreheRunter(); }

        if(tastatur.links()) { dreheLinks(); }
        else if(tastatur.rechts()) { dreheRechts(); }

        blickRichtung.normiere();
    }

    private void pruefeZielErreicht() {
        double distanz = zielPosition.gibDifferenz(position).gibBetrag();

        if (distanz < zielRadius) {
            score++;
            erstelleNeuesZiel();
        }
    }

    private void bewegeFlugzeug() {
        GLVektor vorwaerts = new GLVektor(blickRichtung);

        addiereGeschwindigkeit(vorwaerts, schubVorwaerts * 3);

        double limit = maxGeschwindigkeitMitSchub * schubVorwaerts; // hoechste Gewsch. moeglich mit Schub

        if (geschwindigkeit.gibBetrag() > limit) {
            geschwindigkeit.multipliziere(0.98);
        }

        position.addiere(geschwindigkeit);

        geschwindigkeit.multipliziere(reibung);
    }

    private void addiereGeschwindigkeit(GLVektor richtung, double faktor) {
        GLVektor schub = new GLVektor(richtung);
        schub.multipliziere(faktor);
        geschwindigkeit.addiere(schub);
    }

    private void pruefeGrenzen() {
        boolean grenzeTouched = false;

        if (Math.abs(position.x) > weltgrenze) {
            position.x = Math.signum(position.x) * weltgrenze;
            geschwindigkeit.x = 0;
            grenzeTouched = true;
        }

        if (position.y > weltgrenze) {
            position.y = weltgrenze;
            geschwindigkeit.y = 0;
            grenzeTouched = true;
        }

        if (position.y < minHoehe) {
            position.y = minHoehe;
            geschwindigkeit.y = 0;
            grenzeTouched = true;
        }

        if (Math.abs(position.z) > weltgrenze) {
            position.z = Math.signum(position.z) * weltgrenze;
            geschwindigkeit.z = 0;
            grenzeTouched = true;
        }
    }

    private void aktualisiereKamera() {
        if (!renderToggle) return;

        kamera.setzePosition(position.x, position.y, position.z);

        double zielX = position.x + blickRichtung.x * 100;
        double zielY = position.y + blickRichtung.y * 100;
        double zielZ = position.z + blickRichtung.z * 100;

        kamera.setzeBlickpunkt(zielX, zielY, zielZ);
    }

    public void erstelleNeuesZiel() {
        if (zielKugel != null) {
            zielKugel.loesche();
            zielKugel = null;
        }

        fuellePfadAuf();

        if (!zielPfadPositionen.isEmpty()) {
            zielPosition = zielPfadPositionen.poll(); 
            naechstesZielPosition = zielPfadPositionen.peek(); // nur Angucken

            if (renderToggle) {
                if (!zielKugeln.isEmpty()) {
                    zielKugel = zielKugeln.poll();
                    zielKugel.setzeFarbe(1, 1, 0);
                } else {
                    zielKugel = new GLKugel(zielPosition.x, zielPosition.y, zielPosition.z, zielRadius);
                    zielKugel.setzeFarbe(1, 1, 0);
                }
            }
        }
    }

    public double[] gibDaten() {
        double[] daten = new double[15];

        // RICHTUNG + DISTANZ durch Skalierung
        GLVektor zielVektor = zielPosition.gibDifferenz(position);
        GLVektor naechstesZielVektor = naechstesZielPosition.gibDifferenz(position);

        // Skaliert durch weltgrenze
        daten[0] = zielVektor.x / weltgrenze;
        daten[1] = zielVektor.y / weltgrenze;
        daten[2] = zielVektor.z / weltgrenze;

        daten[3] = naechstesZielVektor.x / weltgrenze;
        daten[4] = naechstesZielVektor.y / weltgrenze;
        daten[5] = naechstesZielVektor.z / weltgrenze;

        // Geschwindigkeit normiert
        daten[6] = geschwindigkeit.x / maxGeschwindigkeit;
        daten[7] = geschwindigkeit.y / maxGeschwindigkeit;
        daten[8] = geschwindigkeit.z / maxGeschwindigkeit;

        // Blickrichtung
        daten[9] = blickRichtung.x;
        daten[10] = blickRichtung.y;
        daten[11] = blickRichtung.z;

        // Position normiert
        daten[12] = position.x / weltgrenze;
        daten[13] = position.y / weltgrenze;
        daten[14] = position.z / weltgrenze;

        return daten;
    }

    private void fuellePfadAuf() {
        double schrittweite = 0.05; 

        while (zielPfadPositionen.size() < 200) {
            // Acht
            double xBase = Math.sin(generationsWert) * (weltgrenze * 0.7) * 1.5;
            double zBase = Math.sin(2 * generationsWert) * (weltgrenze * 0.7);
            double yBase = startY + (Math.sin(generationsWert * 0.2) * 800);

            // Random Noise
            double xNoise = Math.sin(generationsWert * 3.5 + pfadZufallSeed) * 150;
            double yNoise = Math.sin(generationsWert * 2.1) * 200;
            double zNoise = Math.sin(generationsWert * 4.2 + pfadZufallSeed) * 150;

            double x = xBase + xNoise;
            double y = yBase + yNoise;
            double z = zBase + zNoise;

            GLVektor neuePos = new GLVektor(x, y, z);
            zielPfadPositionen.add(neuePos);

            if (renderToggle) {
                GLKugel k = new GLKugel(x, y, z, zielRadius);
                k.setzeFarbe(0, 0.6, 0.6);
                zielKugeln.add(k);
            }

            generationsWert += schrittweite;
        }
    }

    public void setzeSchubVorwaerts(double staerke) {
        schubVorwaerts = staerke;
    }

    public void dreheLinks() {
        blickRichtung.rotiere(drehwinkel, 0, 1, 0);
    }

    public void dreheRechts() {
        blickRichtung.rotiere(-drehwinkel, 0, 1, 0);
    }

    public void dreheHoch() {
        if (blickRichtung.y > 0.98) {
            blickRichtung.y = 0.95;
            return;
        }

        GLVektor rechts = blickRichtung.gibKreuzprodukt(new GLVektor(0, 1, 0));

        if (rechts.gibBetrag() < 0.2) {
            rechts = letzterRechtsVektor;
        }

        blickRichtung.rotiere(drehwinkel, rechts.x, rechts.y, rechts.z);
        letzterRechtsVektor = rechts;
    }

    public void dreheRunter() {
        if (blickRichtung.y < -0.98) {
            blickRichtung.y = -0.95;
            return;
        }

        GLVektor rechts = blickRichtung.gibKreuzprodukt(new GLVektor(0, 1, 0));

        if (rechts.gibBetrag() < 0.2) {
            rechts = letzterRechtsVektor;
        }

        blickRichtung.rotiere(-drehwinkel, rechts.x, rechts.y, rechts.z);
        letzterRechtsVektor = rechts;
    }

    public void reset() {
        while (!zielKugeln.isEmpty()) {
            GLKugel k = zielKugeln.poll();
            if (k != null) k.loesche();
        }

        zielPfadPositionen.clear();
        zielKugeln.clear();

        //generationsWert = Math.random() * (Math.PI / 5);

        generationsWert = 0.05;

        pfadZufallSeed = Math.random() * 100;

        position = new GLVektor(startX, startY, startZ);
        geschwindigkeit = new GLVektor(0, 0, 0);
        blickRichtung = new GLVektor(0, 0, -1);
        score = 0;
        schubVorwaerts = 0;

        erstelleNeuesZiel();

        if (renderToggle) {
            kamera.setzePosition(position);
            GLVektor blickZiel = new GLVektor(position);
            blickZiel.z -= blickpunktDistanz;
            kamera.setzeBlickpunkt(blickZiel);
            blickRichtung.rotiere(-142, 0, 1, 0);
        }
    }

    public int getScore() {
        return score;
    }

    public double gibDistanzZumZiel() {
        return zielPosition.gibDifferenz(position).gibBetrag();
    }

    public GLVektor getPosition() {
        return new GLVektor(position);
    }

    public GLVektor getGeschwindigkeit() {
        return new GLVektor(geschwindigkeit);
    }

    public void setRenderToggle(boolean status) {
        renderToggle = status;

        if (renderToggle) {

            // aktuelle Zielkugel erstellen
            if (zielKugel == null && zielPosition != null) {
                zielKugel = new GLKugel(zielPosition.x, zielPosition.y, zielPosition.z, zielRadius);
                zielKugel.setzeFarbe(1, 1, 0); // Gelb
            }

            // Kugeln uebertragen und neu erstellen um zielPfadpositionen und zielKugeln zu synchronisieren
            while (!zielKugeln.isEmpty()) {
                GLKugel k = zielKugeln.poll();
                if (k != null) k.loesche();
            }
            List<GLVektor> tempPositionen = new ArrayList<>();
            while (!zielPfadPositionen.isEmpty()) {
                tempPositionen.add(zielPfadPositionen.poll());
            }
            for (GLVektor pos : tempPositionen) {
                zielPfadPositionen.add(pos);

                GLKugel k = new GLKugel(pos.x, pos.y, pos.z, zielRadius);
                k.setzeFarbe(0, 0.6, 0.6);
                zielKugeln.add(k);
            }

        } else {
            if (zielKugel != null) {
                zielKugel.loesche();
                zielKugel = null;
            }
            while (!zielKugeln.isEmpty()) {
                GLKugel k = zielKugeln.poll();
                k.loesche();
            }
        }
    }

    public GLVektor getBlickRichtung() {
        return new GLVektor(blickRichtung);
    }
    // Folgende Methoden von ClaudeCode geschrieben
    public void aktualisiereAnzeige(List<Double> outputs, double besteFitness) {
        String vertikalStatus = outputs.get(1) > 0.6 ? "H" : 
            outputs.get(1) < 0.4 ? "R" : "-";
        String horizontalStatus = outputs.get(2) > 0.6 ? "R" : 
            outputs.get(2) < 0.4 ? "L" : "-";

        String info = String.format(
                "Score: %d | V: %.2f | Schub: %.0f%% | V:%s H:%s | Fit: %.2e",
                score,
                geschwindigkeit.gibBetrag(),
                outputs.get(0) * 100,
                vertikalStatus,
                horizontalStatus,
                besteFitness
            );

        tafel.setzeText(info, textGroesse);
    }

    public void aktualisiereAnzeigeUser() {
        String info = String.format(
                "Score: %d | V: %.2f | Schub: %.0f%%",
                score,
                geschwindigkeit.gibBetrag(),
                schubVorwaerts * 100
            );

        tafel.setzeText(info, textGroesse);
    }
}