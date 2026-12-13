package ui;

import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.time.format.DateTimeParseException;
import java.util.Scanner;

public final class Input {
    private static final DateTimeFormatter DATE = DateTimeFormatter.ofPattern("dd/MM/yyyy");
    private static final Scanner SC = new Scanner(System.in);

    private Input() {}

    public static String line(String prompt) {
        System.out.print(prompt);
        return SC.nextLine().trim();
    }

    public static String required(String prompt) {
        while (true) {
            String s = line(prompt);
            if (!s.isEmpty()) return s;
            System.out.println("  [!] Không được để trống. Vui lòng nhập lại.");
        }
    }

    public static String optional(String prompt) {
        String s = line(prompt);
        return s.isEmpty() ? null : s;
    }

    public static int integer(String prompt, int min, int max) {
        while (true) {
            try {
                int val = Integer.parseInt(required(prompt));
                if (val >= min && val <= max) return val;
                System.out.printf("  [!] Vui lòng nhập số nguyên từ %d đến %d.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Sai định dạng số nguyên. Vui lòng nhập lại.");
            }
        }
    }

    public static Integer optionalInt(String prompt, int min, int max) {
        while (true) {
            String s = line(prompt);
            if (s.isEmpty()) return null;
            try {
                int val = Integer.parseInt(s);
                if (val >= min && val <= max) return val;
                System.out.printf("  [!] Vui lòng nhập số nguyên từ %d đến %d.%n", min, max);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Sai định dạng số nguyên.");
            }
        }
    }

    public static double decimal(String prompt, double min) {
        while (true) {
            try {
                double val = Double.parseDouble(required(prompt));
                if (val >= min) return val;
                System.out.printf("  [!] Giá trị phải >= %,.0f.%n", min);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Sai định dạng số thực.");
            }
        }
    }

    public static Double optionalDecimal(String prompt, double min) {
        while (true) {
            String s = line(prompt);
            if (s.isEmpty()) return null;
            try {
                double val = Double.parseDouble(s);
                if (val >= min) return val;
                System.out.printf("  [!] Giá trị phải >= %,.0f.%n", min);
            } catch (NumberFormatException e) {
                System.out.println("  [!] Sai định dạng số thực.");
            }
        }
    }

    public static LocalDate optionalDate(String prompt) {
        while (true) {
            String s = line(prompt);
            if (s.isEmpty()) return null;
            try {
                return LocalDate.parse(s, DATE);
            } catch (DateTimeParseException e) {
                System.out.println("  [!] Ngày phải đúng định dạng dd/MM/yyyy.");
            }
        }
    }

    public static <E extends Enum<E>> E choose(String prompt, Class<E> enumClass) {
        E[] constants = enumClass.getEnumConstants();
        for (int i = 0; i < constants.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, constants[i]);
        }
        int idx = integer(prompt, 1, constants.length);
        return constants[idx - 1];
    }

    public static <E extends Enum<E>> E chooseOptional(String prompt, Class<E> enumClass) {
        E[] constants = enumClass.getEnumConstants();
        System.out.println("  0. Bỏ qua");
        for (int i = 0; i < constants.length; i++) {
            System.out.printf("  %d. %s%n", i + 1, constants[i]);
        }
        int idx = integer(prompt, 0, constants.length);
        return idx == 0 ? null : constants[idx - 1];
    }

    public static boolean confirm(String prompt) {
        while (true) {
            String s = line(prompt + " (y/n): ").toLowerCase();
            if (s.equals("y") || s.equals("yes")) return true;
            if (s.equals("n") || s.equals("no")) return false;
            System.out.println("  [!] Vui lòng nhập y hoặc n.");
        }
    }
}