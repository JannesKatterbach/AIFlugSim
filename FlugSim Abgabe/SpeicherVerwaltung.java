import java.io.*;
import java.util.*;

/*
 * - Zeile 1: Netzstruktur (z.B. "12,20,20,6")
 * - Folgende Zeilen: Schichten mit Gewichten und Biases
 */

public class SpeicherVerwaltung {
    public void netzSpeichern(NeuronalesNetz netz, String dateiname) throws IOException {
        PrintWriter writer = new PrintWriter(new FileWriter(dateiname));

        try {
            // Zeile 1 Struktur speichern
            schreiberStruktur(writer, netz);

            // Zeilen 2ff. Gewichte und Biases speichern
            schreibeParameter(writer, netz);

            System.out.println("KI gespeichert in: " + dateiname);
        } finally {
            writer.close();
        }
    }

    public NeuronalesNetz netzLaden(String dateiname) throws IOException {
        File datei = new File(dateiname);

        if (!datei.exists()) {
            System.out.println("Datei nicht gefunden: " + dateiname);
            return null;
        }

        Scanner scanner = new Scanner(datei);

        try {
            // Zeile 1 Struktur lesen
            List<Integer> struktur = leseStruktur(scanner);

            NeuronalesNetz netz = new NeuronalesNetz(struktur);

            // Zeilen 2ff Gewichte und Biases lesen
            leseParameter2(scanner, netz);

            System.out.println("KI geladen aus: " + dateiname);
            return netz;

        } finally {
            scanner.close();
        }
    }

    private void schreiberStruktur(PrintWriter writer, NeuronalesNetz netz) {
        StringBuilder struktur = new StringBuilder();
        struktur.append(netz.getEingabeNeuronen());

        for (Schicht schicht : netz.getSchichten()) {
            struktur.append(",").append(schicht.getNeuronenAnzahl());
        }

        writer.println(struktur.toString());
    }

    private void schreibeParameter(PrintWriter writer, NeuronalesNetz netz) {
        for (Schicht schicht : netz.getSchichten()) {
            writer.println("----------SCHICHT----------");

            for (int i = 0; i < schicht.getNeuronenAnzahl(); i++) {
                writer.println("----NEURON----");

                // Bias
                writer.println(schicht.getBiases()[i]);

                writer.println("--GEWICHTE--");

                // Gewichte
                for (int j = 0; j < schicht.getEingabeGroesse(); j++) {
                    writer.println(schicht.getGewichte()[i][j]);
                }
            }
        }
    }

    private List<Integer> leseStruktur(Scanner scanner) {
        String[] strukturTeile = scanner.nextLine().split(",");
        List<Integer> struktur = new ArrayList<>();

        for (String teil : strukturTeile) {
            //.parseInt ließt Integer
            struktur.add(Integer.parseInt(teil.trim()));
        }

        return struktur;
    }

    private void leseParameter2(Scanner scanner, NeuronalesNetz netz) {
        scanner.useLocale(Locale.US); // Was ein super Bug :) -> Macht Punkt als Dezimaltrenner

        for (Schicht schicht : netz.getSchichten()) {
            for (int i = 0; i < schicht.getNeuronenAnzahl(); i++) {

                // suche den Bias
                while (scanner.hasNext() && !scanner.hasNextDouble()) {
                    scanner.next(); 
                }
                if (scanner.hasNextDouble()) {
                    schicht.getBiases()[i] = scanner.nextDouble();
                }

                // suche die Gewichte
                for (int j = 0; j < schicht.getEingabeGroesse(); j++) {
                    while (scanner.hasNext() && !scanner.hasNextDouble()) {
                        scanner.next();
                    }
                    if (scanner.hasNextDouble()) {
                        schicht.getGewichte()[i][j] = scanner.nextDouble();
                    }
                }
            }
        }
    }
}
