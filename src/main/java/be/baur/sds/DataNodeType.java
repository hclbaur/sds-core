package be.baur.sds;

import java.util.Map;
import java.util.Objects;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;
import java.util.regex.Pattern;

import be.baur.sds.types.BinaryNodeType;
import be.baur.sds.types.BooleanNodeType;
import be.baur.sds.types.DataType;
import be.baur.sds.types.DateNodeType;
import be.baur.sds.types.DateTimeNodeType;
import be.baur.sds.types.DecimalNodeType;
import be.baur.sds.types.IntegerNodeType;
import be.baur.sds.types.StringNodeType;


/**
 * This abstract class defines a generic SDA node type with a value. It is
 * extended by the data node types that implement various data types:
 * {@code StringNodeType}, {@code IntegerNodeType}, {@code BooleanNodeType},
 * etc. In addition, it has static methods for registration and lookup.
 * 
 * A {@code DataNodeType} is intrinsically linked to a {@link DataType}
 * which may be one of the built-in SDS data types, or a custom one.
 */
public abstract class DataNodeType <T> extends NodeType {

	private Pattern pattern;		    // pre-compiled pattern, default null
	private boolean nullable; 	        // null-ability (if that is a word), default false
	final private DataType<T> datatype; // the data type we are associated with, set once

	
	/**
	 * Creates a type that defines a node with the specified name and 
	 * a value of the specified data type.
	 * 
	 * @param name a valid node name
	 * @param datatype a data type, not null
	 * @throws IllegalArgumentException if the name is invalid
	 */
	protected DataNodeType(String name, DataType<T> datatype) {
		super(name);
		this.datatype = Objects.requireNonNull(datatype, "data type must not be null");
	}


	/**
	 * Returns the data type for a node of this type.
	 * 
	 * @return a data type, not null or empty
	 */
	public final DataType<T> getDataType() {
		return datatype;
	}


	/**
	 * Returns the lexical space restriction pattern for the data type. This method
	 * will return a null reference if no pattern has been set.
	 * 
	 * @return a (pre-compiled) pattern, may be null
	 */
	public Pattern getPattern() {
		return pattern;
	}

	
	/**
	 * Sets the lexical space restriction pattern for the data type.
	 * 
	 * @param pattern a (pre-compiled) pattern, may be null
	 */
	public void setPattern(Pattern pattern) {
		this.pattern = pattern;
	}

	
	/**
	 * Returns whether an empty value is allowed for this data type (nullable).
	 * 
	 * @return true or false
	 */
	public boolean isNullable() {
		return nullable;
	}


	/**
	 * Sets whether an empty value is allowed for this data type (nullable).
	 * 
	 * @param nullable true or false
	 */
	public void setNullable(boolean nullable) {
		this.nullable = nullable;
	}

	
	private static final class RegisteredType {
		private final DataType<?> dataType;
		private final Function<String, DataNodeType<?>> constructor;

		private RegisteredType(DataType<?> dataType,
				Function<String, DataNodeType<?>> constructor) {
			this.dataType = dataType;
			this.constructor = constructor;
		}
	}

	private static final Map<String, RegisteredType> registry = new ConcurrentHashMap<>();
	
	// register native SDS data node types
	static {
		register(StringNodeType::new);
		register(BinaryNodeType::new);
		register(IntegerNodeType::new);
		register(DecimalNodeType::new);
		register(DateNodeType::new);
		register(DateTimeNodeType::new);
		register(BooleanNodeType::new);
	}

	
	/**
	 * Registers a constructor function for a specified data node type and its
	 * associated data type. An exception is thrown if a data type with the same
	 * name was already registered.
	 * 
	 * @param func a data node type constructor function, not null
	 * @throws IllegalArgumentException if the date type was already registered
	 */
	public static void register(Function<String, DataNodeType<?>> func) {
		
		Objects.requireNonNull(func, "constructor function must not be null");
		
		// instantiate a a dummy node type to get to the associated data type
		DataType<?> dt = func.apply("dummy").getDataType();
		String name = dt.getName();
		
		RegisteredType existing = registry.putIfAbsent(name, new RegisteredType(dt, func));
		if (existing != null)
			throw new IllegalArgumentException("type '" + name + "' is already registered");
	}


	/**
	 * Returns a constructor function for the specified data node type, or throws an
	 * exception if the type is unknown (e.g. if it has not been registered).
	 * 
	 * @param name the name of the data type
	 * @return a constructor function
	 * @throws IllegalArgumentException if the type is not known
	 */
	public static Function<String, DataNodeType<?>> getConstructor(String name) {
		RegisteredType registered = getRegisteredType(name);
		return registered.constructor;
	}
	
	
	/**
	 * Returns a registered data type, or throws an exception if the type is unknown
	 * (e.g. if it has not been registered).
	 * 
	 * @param name the name of the data type
	 * @return a data type
	 * @throws IllegalArgumentException if the type is not known
	 */
	public static DataType<?> getDataType(String name) {
		RegisteredType registered = getRegisteredType(name);
		return registered.dataType;
	}


	/**
	 * Returns true if a specific data type was registered, and false otherwise.
	 * 
	 * @param type the name of the data type
	 * @return true or false
	 */
	public static boolean isRegistered(String type) {
		return type != null && registry.containsKey(type);
	}


	private static RegisteredType getRegisteredType(String name) {
		if (name == null)
			throw new IllegalArgumentException("type '" + name + "' is unknown");
		RegisteredType registered = registry.get(name);
		if (registered == null)
			throw new IllegalArgumentException("type '" + name + "' is unknown");
		return registered;
	}

}
