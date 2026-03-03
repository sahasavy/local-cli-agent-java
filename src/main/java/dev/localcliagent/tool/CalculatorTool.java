package dev.localcliagent.tool;

import net.objecthunter.exp4j.ExpressionBuilder;

import java.util.List;
import java.util.Map;

public class CalculatorTool implements BaseTool {

    @Override
    public String name() {
        return "calculator";
    }

    @Override
    public String description() {
        return "Evaluate a mathematical expression. Supports basic arithmetic (+, -, *, /, ^) "
                + "and functions like sqrt, sin, cos, tan, log, abs, ceil, floor.";
    }

    @Override
    public Map<String, Object> parameters() {
        return Map.of(
                "type", "object",
                "properties", Map.of(
                        "expression", Map.of("type", "string", "description", "The math expression to evaluate, e.g. \"2 * 3 + 1\", \"sqrt(144)\".")
                ),
                "required", List.of("expression")
        );
    }

    @Override
    public String execute(Map<String, Object> arguments) {
        String expression = (String) arguments.get("expression");
        if (expression == null || expression.isBlank()) {
            return "Error: 'expression' is required.";
        }

        try {
            double result = new ExpressionBuilder(expression).build().evaluate();

            String formatted = (result == Math.floor(result) && !Double.isInfinite(result))
                    ? String.valueOf((long) result)
                    : String.valueOf(result);

            return expression.trim() + " = " + formatted;
        } catch (Exception e) {
            return "Error evaluating expression: " + e.getMessage();
        }
    }
}
