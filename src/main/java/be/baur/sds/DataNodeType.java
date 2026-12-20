package be.baur.sds;

import java.util.HashMap;
import java.util.Map;
import java.util.Objects;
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
	 * Creates a type that defines a node with the specified name and data type.
	 * 
	 * @param name a valid node name
	 * @throws IllegalArgumentException if the name is invalid
	 */
	protected DataNodeType(String name, DataType<T> datatype) {
		super(name);
		this.datatype = datatype;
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

	
	// maps that holds all registered data types
	private static final Map<String, DataType<?>> datatypes = new HashMap<>();

	// map that holds all registered data node type constructor functions
	private static final Map<String, Function<String, DataNodeType<?>>> constructors = new HashMap<>();
	
	// register native SDS data node types
	static {
		register(DataType.STRING.getName(), StringNodeType::new);
		register(DataType.BINARY.getName(), BinaryNodeType::new);
		register(DataType.INTEGER.getName(), IntegerNodeType::new);
		register(DataType.DECIMAL.getName(), DecimalNodeType::new);
		register(DataType.DATE.getName(), DateNodeType::new);
		register(DataType.DATETIME.getName(), DateTimeNodeType::new);
		register(DataType.BOOLEAN.getName(), BooleanNodeType::new);
	}

	
	/**
	 * Registers a constructor function for a specified data node type. The type
	 * parameter is the name of the associated data type, e.g. "string", "integer",
	 * "boolean", etc. An exception is thrown if the name is not allowed or is
	 * already bound to a registered data type.
	 * 
	 * @param type the name of the data type, not null or empty
	 * @param func a data node type constructor function, not null
	 * @throws IllegalArgumentException if the type is not allowed or already used
	 */
	public static void register(String type, Function<String, DataNodeType<?>> func) {
		
		Objects.requireNonNull(func, "constructor function must not be null");
		if (! SDS.isIdentifier(type))
			throw new IllegalArgumentException("type '" + type + "' is not allowed");

		DataType<?> dt = func.apply("tmp").getDataType();
		
		synchronized (datatypes) {
			
			if (datatypes.containsKey(type))
				throw new IllegalArgumentException("type '" + type + "' is already registered");
			
			datatypes.put(type, dt);
			constructors.put(type, func);
		}
	}


	/**
	 * Returns a constructor function for the specified data node type, or throws an
	 * exception if the type is unknown (e.g. if it has not been registered).
	 * 
	 * @param type the name of the data type
	 * @return a constructor function
	 * @throws IllegalArgumentException if the type is not known
	 */
	public static Function<String, DataNodeType<?>> getConstructor(String type) {
		if (! isRegistered(type))
			throw new IllegalArgumentException("type '" + type + "' is unknown");
		return constructors.get(type);
	}
	
	
	/**
	 * Returns a registered data type, or throws an exception if the type is unknown
	 * (e.g. if it has not been registered).
	 * 
	 * @param type the name of the data type
	 * @return a data type
	 * @throws IllegalArgumentException if the type is not known
	 */
	public static DataType<?> getDataType(String type) {
		if (! isRegistered(type))
			throw new IllegalArgumentException("type '" + type + "' is unknown");
		return datatypes.get(type);
	}


	/**
	 * Returns true if a specific data type was registered, and false otherwise.
	 * 
	 * @param type the name of the data type
	 * @return true or false
	 */
	public static boolean isRegistered(String type) {
		return type == null ? false : datatypes.containsKey(type);
	}

}
