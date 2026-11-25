package vao211.spellenginestatview.client.stat;

import java.text.DecimalFormat;
import java.text.DecimalFormatSymbols;
import java.util.Locale;

public final class StatFormat {
	private static final DecimalFormat INT_FMT = new DecimalFormat("0", DecimalFormatSymbols.getInstance(Locale.US));
	private static final DecimalFormat ONE_DEC_FMT = new DecimalFormat("0.#", DecimalFormatSymbols.getInstance(Locale.US));
	private static final DecimalFormat TWO_DEC_FMT = new DecimalFormat("0.##", DecimalFormatSymbols.getInstance(Locale.US));
	private static final DecimalFormat THREE_DEC_FMT = new DecimalFormat("0.###", DecimalFormatSymbols.getInstance(Locale.US));

	private StatFormat() {
	}

	public static String number(double value) {
		if (!Double.isFinite(value)) {
			return "0";
		}
		if (Math.abs(value) < 0.005) {
			return "0";
		}
		if (Math.abs(value - Math.rint(value)) < 0.005) {
			return INT_FMT.format(Math.rint(value));
		}
		return TWO_DEC_FMT.format(value);
	}

	public static String speed(double value) {
		if (!Double.isFinite(value)) {
			return "0";
		}
		return THREE_DEC_FMT.format(value);
	}

	public static String percent(double percentValue) {
		if (!Double.isFinite(percentValue)) {
			return "0%";
		}
		if (Math.abs(percentValue) < 0.05) {
			return "0%";
		}
		return ONE_DEC_FMT.format(percentValue) + "%";
	}

	public static String signedPercent(double percentValue) {
		if (!Double.isFinite(percentValue) || Math.abs(percentValue) < 0.05) {
			return "0%";
		}
		String prefix = percentValue > 0 ? "+" : "";
		return prefix + ONE_DEC_FMT.format(percentValue) + "%";
	}
}
