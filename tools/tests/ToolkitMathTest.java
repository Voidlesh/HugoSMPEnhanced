import com.hugosmpenhanced.client.feature.toolkit.ToolkitMath;

/** Standalone regression test: javac ToolkitMath.java ToolkitMathTest.java, then java ToolkitMathTest. */
public class ToolkitMathTest {
	public static void main(String[] args) {
		var p = ToolkitMath.profit(10, 1000, 20, 5, 100, 24);
		check(p.investment() == 10000, "investment must include every spawner");
		check(p.grossPerHour() == 1000, "drops are per spawner per hour");
		check(p.netPerHour() == 900 && p.total() == 21600, "upkeep is total, not per spawner");
		check(Math.abs(p.breakEvenHours() - 10000.0 / 900) < 0.001, "amortization uses net income");
		check(Double.isInfinite(ToolkitMath.profit(1, 100, 0, 1, 10, 24).breakEvenHours()), "loss must never amortize");
		check(ToolkitMath.number("12,5") == 12.5, "German decimal input");
		check(ToolkitMath.number("NaN") == 0 && ToolkitMath.number("Infinity") == 0 && ToolkitMath.number("-1") == 0, "reject invalid assumptions");
		check(ToolkitMath.matches(false, 10, 9) && !ToolkitMath.matches(false, 10, 11), "AH alerts for cheaper offers");
		check(ToolkitMath.matches(true, 10, 11) && !ToolkitMath.matches(true, 10, 9), "order alerts for higher payouts");
		check(!ToolkitMath.matches(true, 0, 10) && !ToolkitMath.matches(false, 10, Double.NaN), "invalid prices never alert");
		check(ToolkitMath.resetDue(true, 100, 103), "daily tasks reset after offline days");
		check(!ToolkitMath.resetDue(true, 103, 103) && !ToolkitMath.resetDue(false, 100, 103), "same-day and one-time tasks stay done");
		System.out.println("ToolkitMath: 12 regression checks passed");
	}
	private static void check(boolean condition, String message) { if (!condition) throw new AssertionError(message); }
}
