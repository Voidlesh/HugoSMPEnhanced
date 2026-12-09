package com.hugosmpenhanced.client.feature.toolkit;

/** Calculations without Minecraft dependencies, also used by the regression test. */
public final class ToolkitMath {
	private ToolkitMath() { }
	public record Profit(double investment, double grossPerHour, double netPerHour, double hours) {
		public double total() { return netPerHour * hours; }
		public double breakEvenHours() { return netPerHour > 0 ? investment / netPerHour : Double.POSITIVE_INFINITY; }
	}
	public static double number(String text) {
		try {
			double value = Double.parseDouble(text.strip().replace(',', '.'));
			return Double.isFinite(value) && value >= 0 ? Math.min(value, 1.0e15) : 0;
		} catch (RuntimeException e) { return 0; }
	}
	public static Profit profit(double count, double cost, double drops, double price, double upkeep, double hours) {
		return new Profit(count * cost, count * drops * price, count * drops * price - upkeep, hours);
	}
	public static boolean matches(boolean orders, double threshold, double price) {
		return Double.isFinite(threshold) && threshold > 0 && Double.isFinite(price) && price > 0
			&& (orders ? price >= threshold : price <= threshold);
	}
	/** Next local-calendar reset; daily tasks reset once even after several days offline. */
	public static boolean resetDue(boolean daily, long completedDay, long today) {
		return daily && completedDay < today;
	}
}
