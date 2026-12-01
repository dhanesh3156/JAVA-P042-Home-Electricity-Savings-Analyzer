import java.io.*;
import java.util.*;
import java.util.stream.Collectors;

public class HomeElectricitySavingsAnalyzer {
    static final Scanner sc = new Scanner(System.in);
    static final ArrayList<Appliance> appliances = new ArrayList<>();
    static final HashMap<String, Double> monthlyUnits = new HashMap<>();
    static final String FILE = "electricity_report.txt";
    static double slab1Rate = 3.0, slab2Rate = 5.0, slab3Rate = 8.0;

    static class Appliance {
        String name;
        double watts, hours;
        int quantity;
        Appliance(String name, double watts, int quantity, double hours) {
            this.name = name; this.watts = watts;
            this.quantity = quantity; this.hours = hours;
        }
        double dailyUnits() { return watts * quantity * hours / 1000.0; }
        double monthlyUnits(int days) { return dailyUnits() * days; }
    }

    static String input(String prompt) {
        System.out.print(prompt);
        return sc.nextLine().trim();
    }
    static double readDouble(String prompt, double min, double max) {
        while (true) {
            try {
                double v = Double.parseDouble(input(prompt));
                if (!Double.isFinite(v) || v < min || v > max) throw new NumberFormatException();
                return v;
            } catch (NumberFormatException e) {
                System.out.println("Invalid number. Enter a value from " + min + " to " + max);
            }
        }
    }
    static int readInt(String prompt, int min, int max) {
        return (int) readDouble(prompt, min, max); // integer-only check below in caller not needed for menu
    }
    static int readWhole(String prompt, int min, int max) {
        while (true) {
            try {
                int v = Integer.parseInt(input(prompt));
                if (v < min || v > max) throw new NumberFormatException();
                return v;
            } catch (NumberFormatException e) {
                System.out.println("Enter a whole number from " + min + " to " + max);
            }
        }
    }
    static double totalUnits(int days) {
        return appliances.stream().mapToDouble(a -> a.monthlyUnits(days)).sum();
    }
    static double bill(double units) {
        double first = Math.min(units, 100) * slab1Rate;
        double second = Math.min(Math.max(units - 100, 0), 100) * slab2Rate;
        double third = Math.max(units - 200, 0) * slab3Rate;
        return first + second + third;
    }
    static void register() {
        String name = input("Appliance name: ");
        if (name.isEmpty()) { System.out.println("Name cannot be empty."); return; }
        double watts = readDouble("Power rating (watts): ", 0.01, 100000);
        int quantity = readWhole("Quantity: ", 1, 10000);
        double hours = readDouble("Daily usage hours (0-24): ", 0, 24);
        appliances.add(new Appliance(name, watts, quantity, hours));
        System.out.println("Appliance registered successfully.");
    }
    static void showConsumption() {
        if (appliances.isEmpty()) { System.out.println("Add appliances first."); return; }
        int days = readWhole("Days in month (28-31): ", 28, 31);
        System.out.printf("%-18s %12s %14s%n", "Appliance", "Daily kWh", "Monthly kWh");
        for (Appliance a : appliances)
            System.out.printf("%-18s %12.2f %14.2f%n", a.name, a.dailyUnits(), a.monthlyUnits(days));
        System.out.printf("TOTAL: %.2f kWh/month%n", totalUnits(days));
    }
    static void configureTariff() {
        System.out.println("Slabs: 0-100 units, next 100 units, above 200 units.");
        slab1Rate = readDouble("Rate for first 100 (Rs/unit): ", 0, 1000);
        slab2Rate = readDouble("Rate for next 100 (Rs/unit): ", 0, 1000);
        slab3Rate = readDouble("Rate above 200 (Rs/unit): ", 0, 1000);
        System.out.println("Rates updated. These are example configurable slabs, not official rates.");
    }
    static void calculateBill() {
        int days = readWhole("Days in month (28-31): ", 28, 31);
        double units = totalUnits(days);
        System.out.printf("Monthly usage: %.2f kWh | Estimated bill: Rs %.2f%n", units, bill(units));
    }
    static void recordMonth() {
        String month = input("Month label (e.g., 2026-11): ");
        if (!month.matches("\\d{4}-(0[1-9]|1[0-2])")) {
            System.out.println("Use YYYY-MM format."); return;
        }
        int days = readWhole("Days in month (28-31): ", 28, 31);
        monthlyUnits.put(month, totalUnits(days));
        System.out.println("Month recorded (existing label will be replaced).");
    }
    static void compareMonths() {
        if (monthlyUnits.size() < 2) { System.out.println("Record at least two months first."); return; }
        monthlyUnits.entrySet().stream().sorted(Map.Entry.comparingByKey())
            .forEach(e -> System.out.printf("%s: %.2f kWh | Rs %.2f%n", e.getKey(), e.getValue(), bill(e.getValue())));
        String a = input("First month (YYYY-MM): ");
        String b = input("Second month (YYYY-MM): ");
        if (!monthlyUnits.containsKey(a) || !monthlyUnits.containsKey(b)) {
            System.out.println("One or both month labels not found."); return;
        }
        double delta = monthlyUnits.get(a) - monthlyUnits.get(b);
        System.out.printf("Change from %s to %s: %.2f kWh | Estimated bill savings: Rs %.2f%n",
            a, b, delta, bill(monthlyUnits.get(a)) - bill(monthlyUnits.get(b)));
    }
    static void savingsEstimate() {
        if (appliances.isEmpty()) { System.out.println("Add appliances first."); return; }
        int days = readWhole("Days in month (28-31): ", 28, 31);
        double before = totalUnits(days);
        double after = appliances.stream().mapToDouble(a -> {
            double reduction = readDouble("Reduce " + a.name + " by hours/day (0-" + a.hours + "): ", 0, a.hours);
            return a.watts * a.quantity * (a.hours - reduction) * days / 1000.0;
        }).sum();
        System.out.printf("Before: %.2f kWh | After: %.2f kWh%n", before, after);
        System.out.printf("Potential savings: %.2f kWh and Rs %.2f/month%n", before - after, bill(before) - bill(after));
    }
    static String report() {
        StringBuilder sb = new StringBuilder("HOME ELECTRICITY SAVINGS ANALYZER REPORT\n");
        sb.append("Tariffs (Rs/unit): 0-100=").append(slab1Rate)
          .append(", 101-200=").append(slab2Rate).append(", 201+=").append(slab3Rate).append("\n");
        sb.append("Appliances (30-day estimates):\n");
        appliances.stream().sorted(Comparator.comparing(a -> a.name.toLowerCase(Locale.ROOT)))
          .forEach(a -> sb.append(String.format(Locale.US,
              "%s | %.0f W | Qty %d | %.1f h/day | %.2f kWh/month%n",
              a.name, a.watts, a.quantity, a.hours, a.monthlyUnits(30))));
        double units = totalUnits(30);
        sb.append(String.format(Locale.US, "Total: %.2f kWh | Estimated bill: Rs %.2f%n", units, bill(units)));
        sb.append("Recorded months:\n");
        monthlyUnits.entrySet().stream().sorted(Map.Entry.comparingByKey())
          .forEach(e -> sb.append(String.format(Locale.US, "%s | %.2f kWh | Rs %.2f%n",
              e.getKey(), e.getValue(), bill(e.getValue()))));
        return sb.toString();
    }
    static void saveReport() {
        try (PrintWriter writer = new PrintWriter(new FileWriter(FILE))) {
            writer.print(report());
            System.out.println("Saved to " + FILE);
        } catch (IOException e) { System.out.println("Save failed: " + e.getMessage()); }
    }
    static void readReport() {
        try (BufferedReader reader = new BufferedReader(new FileReader(FILE))) {
            String line;
            while ((line = reader.readLine()) != null) System.out.println(line);
        } catch (IOException e) { System.out.println("Cannot read report: " + e.getMessage()); }
    }
    public static void main(String[] args) {
        while (true) {
            System.out.println("\n=== HOME ELECTRICITY SAVINGS ANALYZER ===");
            System.out.println("1 Register appliance\n2 Daily/monthly consumption\n3 Configure tariff slabs");
            System.out.println("4 Calculate monthly bill\n5 Record a month\n6 Compare months");
            System.out.println("7 Estimate savings by reducing hours\n8 Show report\n9 Save report to file");
            System.out.println("10 Read saved report\n0 Exit");
            int choice = readWhole("Choose: ", 0, 10);
            switch (choice) {
                case 1: register(); break;
                case 2: showConsumption(); break;
                case 3: configureTariff(); break;
                case 4: calculateBill(); break;
                case 5: recordMonth(); break;
                case 6: compareMonths(); break;
                case 7: savingsEstimate(); break;
                case 8: System.out.print(report()); break;
                case 9: saveReport(); break;
                case 10: readReport(); break;
                case 0: System.out.println("Goodbye!"); return;
            }
        }
    }
}
