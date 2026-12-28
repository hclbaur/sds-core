package be.baur.sds.common;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

import be.baur.sds.SDS;

/**
 * This class defines static constants for the built-in SDS data types, and
 * methods to define and work with new or custom ones.
 *
 * @param <T> the Java type corresponding to this SDS data type
 */
public final class DataType<T> {
	
	
	/**
	 * The SDS string type. Any string is a valid string.
	 */
	public static final DataType<String> STRING = new DataType<>("string", 
		s -> s // strings are immutable so just return the original
	);
	
	
	/**
	 * The SDS binary type. Any Base64-encoded string is a valid binary.
	 */
	public static final DataType<byte[]> BINARY = new DataType<>("binary", 
		// throws IllegalArgumentException if not valid Base64
		s -> Base64.getDecoder().decode(s)
	);

	
	/**
	 * The SDS integer type. Any string that can be converted to an Integer is a
	 * valid integer.
	 */
	public static final DataType<Integer> INTEGER = new DataType<>("integer", 
		// throws NumberFormatException if not a valid integer
		s -> Integer.valueOf(s)
	);

	
	/**
	 * Regular expression to match valid decimal strings. Allows for an optional
	 * sign, at least one digit before or after a decimal point, and an optional
	 * exponent.
	 */
	public static final String DECIMAL_REGEXP 
		= "[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?";
	 // = "[-+]?\\d*\\.?\\d+([eE][-+]?\\d+)?"); alternative that does not allow trailing dot

	private static final Pattern decimalPattern = Pattern.compile(DECIMAL_REGEXP);

	/*
	 * Helper to return a Double value constructed from a string. If the string is
	 * null or does not match {@link DECIMAL_REGEXP}, or if the resulting Double is
	 * NaN or non-finite, this method throws a {@code NumberFormatException}.
	 */
	private static final Double decimalConstructor(String s) {
		if (s == null || ! decimalPattern.matcher(s).matches())
			throw new NumberFormatException("unsupported or non-numeric format (" + s + ")");
		Double d = Double.valueOf(s);
		if (Double.isNaN(d) /* unlikely */ || Double.isInfinite(d))
			throw new NumberFormatException("not a number or infinite (" + s + ")");
		return d;
	}
	
	/**
	 * The SDS decimal type. Any string that matches {@link DECIMAL_REGEXP} and does
	 * not evaluate to {@code NaN} or a non-finite number is a valid decimal.
	 */
	public static final DataType<Double> DECIMAL = new DataType<>("decimal", 
		// throws NumberFormatException if not a valid decimal
		s -> decimalConstructor(s)
	);

	
	/**
	 * The SDS date type. Any string that can be parsed with
	 * {@link DateTimeFormatter#ISO_LOCAL_DATE} is a valid date.
	 */
	public static final DataType<LocalDate> DATE = new DataType<>("date",
		// throws DateTimeParseException if not a valid date
		s -> LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE)
	);

	
	/**
	 * The SDS datetime type. Any string that can be parsed with
	 * {@link DateTimeFormatter#ISO_OFFSET_DATE_TIME} is a valid datetime.
	 */
	public static final DataType<ZonedDateTime> DATETIME = new DataType<>("datetime", 
		// throws DateTimeParseException if not a valid datetime
		s -> ZonedDateTime.parse(s, DateTimeFormatter.ISO_OFFSET_DATE_TIME)
	);

	
	/**
	 * The SDS boolean type. Only "true" and "false" are valid booleans.
	 */
	public static final DataType<Boolean> BOOLEAN = new DataType<>("boolean", 
		s -> {
			if (s != null && (s.equals("true") || s.equals("false")))
				return Boolean.valueOf(s);
			throw new IllegalArgumentException("either true or false is expected");
		}
	);
	
	

	private final String name; // the name of this data type	
	// function to construct a value of this data type from a string
	private final Function<String, T> constructor;

	
	/**
	 * Creates a new data type with the specified name and constructor function.
	 * 
	 * @implSpec the name validation is based on {@link SDS#isIdentifier}.
	 * @param name        the name of this data type, not null or empty
	 * @param constructor a function to create a value of this type from a string,
	 *                    not null
	 * @throws IllegalArgumentException if the name is not allowed
	 */
	public DataType(String name, Function<String, T> constructor) {
		
		this.constructor = Objects.requireNonNull(constructor, "constructor function must not be null");
		
		if (! SDS.isIdentifier(name))
			throw new IllegalArgumentException("invalid name (" + name + ") for a data type");
		this.name = name;
	}

	
	/**
	 * Returns the name of this data type.
	 * 
	 * @return the name of this data type, not null or empty
	 */
	public final String getName() {
		return name;
	}


	/**
	 * Returns the constructor function that creates a value of this type from a
	 * string. When applied, the function may throw a {@code RuntimeException} if a
	 * valid value cannot be constructed.
	 *
	 * @return a function to create a value of this type from a string, not null
	 */
	public final Function<String, T> getConstructor() {
		return constructor;
	}
	
	
	/**
	 * Returns a value of this type created from a string.
	 *
	 * @param s a string to be converted
	 * @return a value of this type, not null
	 * @throws RuntimeException if a valid value cannot be constructed
	 */
	public final T valueFrom(String s) {
		return constructor.apply(s);
	}

}
