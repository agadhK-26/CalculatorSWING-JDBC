import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.sql.*;

public class StylishCalculator extends JFrame {
    private JTextField display;
    private String operator = "";
    private double firstValue = 0;
    private boolean isOperatorClicked = false;

    // JDBC setup
    private final String DB_URL = "jdbc:mysql://localhost:3306/calculatordb";
    private final String DB_USER = "root";
    private final String DB_PASS = "agadhk";

    public StylishCalculator() {
        setTitle("Smart Calculator");
        setSize(400, 550);
        setLocationRelativeTo(null);
        setDefaultCloseOperation(EXIT_ON_CLOSE);
        setLayout(new BorderLayout(10, 10));
        getContentPane().setBackground(new Color(245, 245, 255)); // light lavender

        createTableIfNotExists(); // ensure DB + table exists

        // Display area
        display = new JTextField();
        display.setFont(new Font("Segoe UI", Font.BOLD, 28));
        display.setEditable(false);
        display.setHorizontalAlignment(JTextField.RIGHT);
        display.setBackground(new Color(230, 230, 250));
        display.setBorder(BorderFactory.createEmptyBorder(10, 10, 10, 10));
        add(display, BorderLayout.NORTH);

        // Buttons panel
        JPanel buttonPanel = new JPanel();
        buttonPanel.setLayout(new GridLayout(5, 4, 10, 10));
        buttonPanel.setBackground(new Color(240, 248, 255));

        String[] buttons = {
                "7", "8", "9", "/",
                "4", "5", "6", "*",
                "1", "2", "3", "-",
                "0", ".", "=", "+",
                "C", "History", "←", "Exit"
        };

        for (String text : buttons) {
            JButton btn = new JButton(text);
            styleButton(btn, text);
            btn.addActionListener(e -> handleButtonClick(e.getActionCommand()));
            buttonPanel.add(btn);
        }

        add(buttonPanel, BorderLayout.CENTER);
    }

    private void styleButton(JButton btn, String text) {
        btn.setFont(new Font("Segoe UI", Font.BOLD, 18));
        btn.setFocusPainted(false);
        btn.setForeground(Color.WHITE);
        btn.setOpaque(true);
        btn.setBorderPainted(false);

        if ("0123456789.".contains(text)) {
            btn.setBackground(new Color(72, 118, 255)); // blue
        } else if ("+-*/".contains(text)) {
            btn.setBackground(new Color(100, 149, 237)); // cornflower blue
        } else if (text.equals("=")) {
            btn.setBackground(new Color(60, 179, 113)); // green
        } else if (text.equals("C")) {
            btn.setBackground(new Color(220, 20, 60)); // red
        } else if (text.equals("History")) {
            btn.setBackground(new Color(255, 140, 0)); // orange
        } else if (text.equals("←")) {
            btn.setBackground(new Color(70, 130, 180)); // steel blue
        } else if (text.equals("Exit")) {
            btn.setBackground(new Color(128, 0, 0)); // dark red
        }
        btn.setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
    }

    private void handleButtonClick(String command) {
        switch (command) {
            case "C" -> display.setText("");
            case "←" -> {
                String text = display.getText();
                if (!text.isEmpty()) display.setText(text.substring(0, text.length() - 1));
            }
            case "=" -> calculateResult();
            case "History" -> showHistory();
            case "Exit" -> System.exit(0);
            default -> handleInput(command);
        }
    }

    private void handleInput(String input) {
        if ("+-*/".contains(input)) {
            try {
                firstValue = Double.parseDouble(display.getText());
                operator = input;
                isOperatorClicked = true;
            } catch (Exception ignored) {
            }
        } else {
            if (isOperatorClicked) {
                display.setText("");
                isOperatorClicked = false;
            }
            display.setText(display.getText() + input);
        }
    }

    private void calculateResult() {
        try {
            double secondValue = Double.parseDouble(display.getText());
            double result = switch (operator) {
                case "+" -> firstValue + secondValue;
                case "-" -> firstValue - secondValue;
                case "*" -> firstValue * secondValue;
                case "/" -> secondValue == 0 ? Double.NaN : firstValue / secondValue;
                default -> secondValue;
            };
            String expression = firstValue + " " + operator + " " + secondValue + " = " + result;
            display.setText(String.valueOf(result));
            saveCalculation(expression);
        } catch (Exception e) {
            display.setText("Error");
        }
    }

    private void showHistory() {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement stmt = conn.createStatement();
             ResultSet rs = stmt.executeQuery("SELECT * FROM history ORDER BY id DESC LIMIT 10")) {

            StringBuilder history = new StringBuilder("Last 10 Calculations:\n\n");
            while (rs.next()) {
                history.append(rs.getString("calculation"))
                        .append(" (")
                        .append(rs.getTimestamp("created_at"))
                        .append(")\n");
            }

            if (history.toString().equals("Last 10 Calculations:\n\n")) {
                history.append("No history yet.");
            }

            JOptionPane.showMessageDialog(this, history.toString(),
                    "Calculation History", JOptionPane.INFORMATION_MESSAGE);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Error fetching history: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void saveCalculation(String calc) {
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             PreparedStatement pst = conn.prepareStatement(
                     "INSERT INTO history(calculation) VALUES(?)")) {
            pst.setString(1, calc);
            pst.executeUpdate();
            System.out.println("Saved: " + calc);
        } catch (SQLException ex) {
            JOptionPane.showMessageDialog(this,
                    "Database Error: " + ex.getMessage(),
                    "Error", JOptionPane.ERROR_MESSAGE);
        }
    }

    private void createTableIfNotExists() {
        // Step 1: Create DB if not exists
        try (Connection conn = DriverManager.getConnection("jdbc:mysql://localhost:3306/", DB_USER, DB_PASS);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("CREATE DATABASE IF NOT EXISTS calculatordb");
        } catch (SQLException e) {
            e.printStackTrace();
        }

        // Step 2: Connect to DB and create table if not exists
        try (Connection conn = DriverManager.getConnection(DB_URL, DB_USER, DB_PASS);
             Statement stmt = conn.createStatement()) {
            stmt.executeUpdate("""
                CREATE TABLE IF NOT EXISTS history (
                    id INT AUTO_INCREMENT PRIMARY KEY,
                    calculation VARCHAR(255),
                    created_at TIMESTAMP DEFAULT CURRENT_TIMESTAMP
                )
            """);
        } catch (SQLException e) {
            e.printStackTrace();
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(() -> new StylishCalculator().setVisible(true));
    }
}
