import javax.swing.*;
import java.awt.*;

public class ScientificCalculator extends JFrame {

    private final JTextField display;
    private boolean degreeMode = true;
    private double lastAnswer = 0;

    public ScientificCalculator() {
        setTitle("Scientific Calculator");
        setSize(430, 600);
        setDefaultCloseOperation(JFrame.EXIT_ON_CLOSE);
        setLocationRelativeTo(null);
        setLayout(new BorderLayout(8, 8));

        display = new JTextField();
        display.setFont(new Font("Arial", Font.BOLD, 28));
        display.setHorizontalAlignment(JTextField.RIGHT);
        display.setEditable(false);
        display.setBackground(Color.WHITE);
        display.setPreferredSize(new Dimension(400, 75));
        add(display, BorderLayout.NORTH);

        JPanel panel = new JPanel(new GridLayout(8, 5, 6, 6));
        panel.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));

        String[] buttons = {
            "sin", "cos", "tan", "log", "ln",
            "asin", "acos", "atan", "sqrt", "pi",
            "x²", "x³", "x^y", "e", "!",
            "(", ")", "AC", "DEL", "/",
            "7", "8", "9", "*", "%",
            "4", "5", "6", "-", "Ans",
            "1", "2", "3", "+", "=",
            "0", ".", "±", "DEG", "1/x"
        };

        for (String text : buttons) {
            JButton button = new JButton(text);
            button.setFont(new Font("Arial", Font.BOLD, 17));
            button.setFocusPainted(false);

            if (text.equals("=")) {
                button.setBackground(new Color(40, 150, 90));
                button.setForeground(Color.WHITE);
            } else if (text.equals("AC")) {
                button.setBackground(new Color(200, 70, 70));
                button.setForeground(Color.WHITE);
            } else if (text.equals("DEG")) {
                button.setBackground(new Color(70, 120, 190));
                button.setForeground(Color.WHITE);
            } else {
                button.setBackground(new Color(230, 235, 245));
            }

            button.addActionListener(e -> handleButton(text));
            panel.add(button);
        }

        add(panel, BorderLayout.CENTER);
        setVisible(true);
    }

    private void handleButton(String value) {
        String current = display.getText();

        switch (value) {
            case "AC":
                display.setText("");
                break;
            case "DEL":
                if (!current.isEmpty()) {
                    display.setText(current.substring(0, current.length() - 1));
                }
                break;
            case "=":
                calculate();
                break;
            case "DEG":
                degreeMode = !degreeMode;
                display.setText("");
                JOptionPane.showMessageDialog(
                    this, degreeMode ? "Degree Mode ON" : "Radian Mode ON"
                );
                break;
            case "sin": case "cos": case "tan":
            case "asin": case "acos": case "atan":
            case "log": case "ln": case "sqrt":
                display.setText(current + value + "(");
                break;
            case "x²":
                display.setText(current + "^2");
                break;
            case "x³":
                display.setText(current + "^3");
                break;
            case "x^y":
                display.setText(current + "^");
                break;
            case "pi":
                display.setText(current + "pi");
                break;
            case "e":
                display.setText(current + "e");
                break;
            case "Ans":
                display.setText(current + "ans");
                break;
            case "±":
                display.setText(current + "-");
                break;
            case "1/x":
                display.setText(current + "1/(");
                break;
            default:
                display.setText(current + value);
        }
    }

    private void calculate() {
        try {
            Parser parser = new Parser(display.getText(), degreeMode, lastAnswer);
            double result = parser.parse();

            if (!Double.isFinite(result)) {
                throw new ArithmeticException("Invalid result");
            }

            lastAnswer = result;

            if (result == Math.floor(result) && Math.abs(result) < 1.0E15) {
                display.setText(String.format("%.0f", result));
            } else {
                display.setText(String.format("%.10g", result));
            }
        } catch (Exception ex) {
            display.setText("Error");
        }
    }

    static class Parser {
        private final String input;
        private final boolean degrees;
        private final double ans;
        private int pos = 0;

        Parser(String input, boolean degrees, double ans) {
            this.input = input.replaceAll("\\s+", "").toLowerCase();
            this.degrees = degrees;
            this.ans = ans;
        }

        double parse() {
            if (input.isEmpty()) {
                throw new IllegalArgumentException("Empty expression");
            }
            double result = expression();
            if (pos < input.length()) {
                throw new IllegalArgumentException("Invalid expression");
            }
            return result;
        }

        private boolean match(char c) {
            if (pos < input.length() && input.charAt(pos) == c) {
                pos++;
                return true;
            }
            return false;
        }

        private double expression() {
            double x = term();
            while (true) {
                if (match('+')) x += term();
                else if (match('-')) x -= term();
                else return x;
            }
        }

        private double term() {
            double x = unary();
            while (true) {
                if (match('*')) x *= unary();
                else if (match('/')) {
                    double y = unary();
                    if (y == 0) throw new ArithmeticException("Division by zero");
                    x /= y;
                } else return x;
            }
        }

        private double unary() {
            if (match('+')) return unary();
            if (match('-')) return -unary();
            return power();
        }

        private double power() {
            double x = postfix();
            if (match('^')) x = Math.pow(x, unary());
            return x;
        }

        private double postfix() {
            double x = primary();
            while (true) {
                if (match('!')) x = factorial(x);
                else if (match('%')) x /= 100.0;
                else return x;
            }
        }

        private double primary() {
            if (match('(')) {
                double x = expression();
                if (!match(')')) throw new IllegalArgumentException("Missing bracket");
                return x;
            }

            if (pos < input.length()
                    && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
                return number();
            }

            String name = identifier();
            switch (name) {
                case "pi": return Math.PI;
                case "e": return Math.E;
                case "ans": return ans;
                case "sin": case "cos": case "tan":
                case "asin": case "acos": case "atan":
                case "log": case "ln": case "sqrt":
                    if (!match('(')) throw new IllegalArgumentException("Missing function bracket");
                    double x = expression();
                    if (!match(')')) throw new IllegalArgumentException("Missing closing bracket");
                    return function(name, x);
                default:
                    throw new IllegalArgumentException("Unknown function");
            }
        }

        private double function(String name, double x) {
            switch (name) {
                case "sin": return Math.sin(toRadians(x));
                case "cos": return Math.cos(toRadians(x));
                case "tan": return Math.tan(toRadians(x));
                case "asin": return fromRadians(Math.asin(x));
                case "acos": return fromRadians(Math.acos(x));
                case "atan": return fromRadians(Math.atan(x));
                case "log": return Math.log10(x);
                case "ln": return Math.log(x);
                case "sqrt": return Math.sqrt(x);
                default: throw new IllegalArgumentException("Unknown function");
            }
        }

        private double toRadians(double x) {
            return degrees ? Math.toRadians(x) : x;
        }

        private double fromRadians(double x) {
            return degrees ? Math.toDegrees(x) : x;
        }

        private double factorial(double x) {
            if (x < 0 || x != Math.floor(x) || x > 170) {
                throw new ArithmeticException("Invalid factorial");
            }
            double result = 1;
            for (int i = 1; i <= (int) x; i++) result *= i;
            return result;
        }

        private double number() {
            int start = pos;
            while (pos < input.length()
                    && (Character.isDigit(input.charAt(pos)) || input.charAt(pos) == '.')) {
                pos++;
            }
            return Double.parseDouble(input.substring(start, pos));
        }

        private String identifier() {
            int start = pos;
            while (pos < input.length() && Character.isLetter(input.charAt(pos))) pos++;
            if (start == pos) throw new IllegalArgumentException("Invalid input");
            return input.substring(start, pos);
        }
    }

    public static void main(String[] args) {
        SwingUtilities.invokeLater(ScientificCalculator::new);
    }
}
