package be.baur.sds.types;

import java.time.LocalDate;
import java.time.ZonedDateTime;
import java.time.format.DateTimeFormatter;
import java.util.Base64;
import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.regex.Pattern;

/**
 * This class defines static constants for the names and constructors of the
 * built-in SDS data types, and methods to (pre-)register and retrieve those
 * constructors. This allows us to keep code generic and SDS extensible with
 * new or custom data types.
 */
public enum DataType2 implements GenericDataType<Object> {
	
	/** The SDS string type. Any string is a valid string. */
	STRING("string", s -> {
		return s;// strings are immutable so just return the original
	}) {
		@Override
		public Function<String, Object> getConstructor() {
			return s -> {
				return s;// strings are immutable so just return the original
			};
		}
	},
	
	/** The SDS binary type. Any Base64-encoded string is a valid binary. */
	BINARY("binary", s -> {
		// throws IllegalArgumentException if not valid Base64
		return Base64.getDecoder().decode(s);
	}),

	/** The SDS integer type. Any string that can be converted to an integer is a valid integer. */
	INTEGER("integer", s -> {
		// throws NumberFormatException if not a valid integer
		return Integer.valueOf(s);
	}),

	/**
	 * The SDS decimal type. Any string that matches {@link DECIMAL_REGEXP} and does
	 * not evaluate to {@code NaN} or a non-finite number is a valid decimal.
	 */
	DECIMAL("decimal", s -> {
		return decimalConstructor(s);
	}),

	/**
	 * The SDS date type. Any string that can be parsed with
	 * {@link DateTimeFormatter.ISO_LOCAL_DATE} is a valid date.
	 */
	DATE("date", s -> {
		// throws DateTimeParseException if not a valid date
		return LocalDate.parse(s, DateTimeFormatter.ISO_LOCAL_DATE);
	}),

	/**
	 * The SDS datetime type. Any string that can be parsed with
	 * {@link DateTimeFormatter.ISO_OFFSET_DATE_TIME} is a valid datetime.
	 */
	DATETIME("datetime", s -> {
		// throws DateTimeParseException if not a valid datetime
		return ZonedDateTime.parse(s, DateTimeFormatter.ISO_OFFSET_DATE_TIME);
	}),

	/**
	 * The SDS boolean type. Only the strings "true" and "false" are valid boolean
	 * values.
	 */
	BOOLEAN("boolean", s -> {
		if (s != null && (s.equals("true") || s.equals("false")))
			return Boolean.valueOf(s);
		throw new IllegalArgumentException("either true or false is expected");
	});
	
	
	/** The name of this data type. */
	public final String name;
	
	/* Function to construct a value of this data type from a string. */
	private final Function<String, ?> constructor;

	
	/*
	 * Constructs a new data type with the specified name and constructor function.
	 * 
	 * @param name the name of this data type, not null or empty
	 * @param constructor a function to construct a value of this data type from a
	 *                    string, not null
	 */
	private DataType2(String name, Function<String, ?> constructor) {
		this.name = name;
		this.constructor = constructor;
	}

	
	/**
	 * Returns the constructor function for this data type. The function takes a
	 * string and returns a value of this data type. When applied, the function may
	 * throw a {@code RuntimeException} if the string cannot be converted to a value
	 * of this data type.
	 * @param <T>
	 */
	@Override
	public Function<String, Object> getConstructor() {
		// TODO Auto-generated method stub
		return null;
	}

	
	/**
	 * Regular expression to match valid decimal strings. This pattern allows for an
	 * optional sign, at least one digit before or after a decimal point, and an
	 * optional exponent.
	 */
	public static final String DECIMAL_REGEXP 
		= "[+-]?(?:\\d+(?:\\.\\d*)?|\\.\\d+)(?:[eE][+-]?\\d+)?";
	 // = "[-+]?\\d*\\.?\\d+([eE][-+]?\\d+)?"); alternative that does not allow trailing dot

	private static final Pattern decimalPattern = Pattern.compile(DECIMAL_REGEXP);

	/*
	 * Helper to return a Double value constructed from a string. If the string is
	 * null or does not match {@link DECIMAL_REGEXP}, or if the resulting Double is
	 * NaN or non-finite, this method throws a {@code NumberFormatException}.
	 *
	 * @param s the string to convert to a Double
	 * @return the Double value represented by the string
	 * @throws NumberFormatException if the string is null, does not match the
	 *                               decimal pattern, or results in NaN or infinite
	 */
	private static final Double decimalConstructor(String s) {
		if (s == null || ! decimalPattern.matcher(s).matches())
			throw new NumberFormatException("unsupported or non-numeric format (" + s + ")");
		Double d = Double.valueOf(s);
		if (Double.isNaN(d) /* unlikely */ || Double.isInfinite(d))
			throw new NumberFormatException("not a number or infinite (" + s + ")");
		return d;
	}


	/*
	 * Pre-register all native SDS data types.
	 */
	
	// Map that holds constructor functions to produce SDS data types
	private static final Map<String, Function<String, ?>> conmap = new HashMap<String, Function<String, ?>>();
	
	static {
		register(STRING.name, STRING.constructor);
		register(BINARY.name, BINARY.constructor);
		register(INTEGER.name, INTEGER.getConstructor());
		register(DECIMAL.name, DECIMAL.constructor);
		register(DATE.name, DATE.constructor);
		register(DATETIME.name, DATETIME.constructor);
		register(BOOLEAN.name, BOOLEAN.constructor);
	}


	/**
	 * Registers a constructor function for the specified data type. This method
	 * returns true if a constructor was registered and false if a constructor was
	 * already registered for this type. The type and function must not be null.
	 * 
	 * @param type the data type to register, not null or empty
	 * @param func a data type constructor function, not null
	 * @return true or false
	 * @throws IllegalArgumentException if type is null or empty
	 */
	public static boolean register(String type, Function<String, ?> func) {
		
		Objects.requireNonNull(func, "constructor function must not be null");
		if (type == null || type.isEmpty())
			throw new IllegalArgumentException("type must not be null or empty");
		
		if (! conmap.containsKey(type)) {
			conmap.put(type, func);
			return true;
		}
		return false;
	}


	/**
	 * Returns a constructor function for the specified data type, or throws an
	 * exception if the type is unknown (e.g. if it has not been registered).
	 * 
	 * @param type a data type
	 * @return a constructor function
	 * @throws IllegalArgumentException if the type is not known
	 */
	public static Function<String, ?> getConstructor(String type) {
		if (! isRegistered(type))
			throw new IllegalArgumentException("type '" + type + "' is unknown");
		return conmap.get(type);
	}


	/**
	 * Returns true if the argument is a registered data type, and false otherwise.
	 * 
	 * @param type a data type
	 * @return true or false
	 */
	public static boolean isRegistered(String type) {
		return type == null ? false : conmap.containsKey(type);
	}

}
