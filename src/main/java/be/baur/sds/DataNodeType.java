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
 * etc. In addition, it has static methods for registration of these types.
 */
public abstract class DataNodeType <T> extends NodeType {

	private Pattern pattern;		    // pre-compiled pattern, default null
	private boolean nullable; 	        // null-ability (if that is a word), default false
	//final private DataType<T> datatype; // the data type we are associated with, set once

	
	/**
	 * Creates a type that defines a node with the specified name.
	 * 
	 * @param name a valid node name
	 * @throws IllegalArgumentException if the name is invalid
	 */
	protected DataNodeType(String name /*, DataType<T> type */) {
		super(name);
		//this.datatype = type;
	}


	/**
	 * Returns the name of the data type for a node of this type, e.g. "string",
	 * "integer", "boolean", etc.
	 * 
	 * @return a data type, not null or empty
	 */
	public abstract DataType<T> getDataType();
	
	// TEMPORARY!!
	public DataType<T> getDataType2() {
		return null;
	}

	/**
	 * Returns a constructor function that accepts a string and returns a value
	 * appropriate for a node of this type.
	 * <p>
	 * Note: when applied, the function may throw an exception if the argument is
	 * not within the lexical space for this type (e.g. when the supplied string
	 * cannot be converted to a valid value).
	 * 
	 * @return a constructor function
	 */
	public abstract Function<String, T> getDataTypeConstructor();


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
	
	
	/*
	 * Register native SDS data node types.
	 */
	
	static {
		register(DataType.STRING.getName(), StringNodeType::new);
		register(DataType.BINARY.getName(), BinaryNodeType::new);
		register(DataType.INTEGER.getName(), IntegerNodeType::new);
		register(DataType.DECIMAL.getName(), DecimalNodeType::new);
		register(DataType.DATE.getName(), DateNodeType::new);
		register(DataType.DATETIME.getName(), DateTimeNodeType::new);
		register(DataType.BOOLEAN.getName(), BooleanNodeType::new);
	}


	// Map that holds all registered data types
	private static final Map<String, DataType<?>> datatypes = new HashMap<>();
	
	// Map that holds all data node type constructor functions
	private static final Map<String, Function<String, DataNodeType<?>>> constructors = new HashMap<>();
	
	/**
	 * Registers a constructor function for the specified data node type. This
	 * method returns true if a constructor was registered and false if a
	 * constructor was already registered for this type. The type and function must
	 * not be null.
	 * 
	 * @param type the data type, not null or empty
	 * @param func a data node type constructor function, not null
	 * @return true or false
	 * @throws IllegalArgumentException if type is null or empty
	 */
	public static void register(String type, Function<String, DataNodeType<?>> func) {
		
		Objects.requireNonNull(func, "constructor function must not be null");
		if (type == null || type.isEmpty())
			throw new IllegalArgumentException("type must not be null or empty");

		DataNodeType<?> dummy = func.apply("dummy");
		DataType<?> dt = dummy.getDataType2();
		
		synchronized (type) {
			
			if (datatypes.containsKey(type))
				throw new IllegalArgumentException("type '" + type + "' has already been registered");
			
			datatypes.put(type, dt);
			constructors.put(type, func);
		}
	}


	/**
	 * Returns a constructor function for the specified data node type, or throws an
	 * exception if the type is unknown (e.g. if it has not been registered).
	 * 
	 * @param type a data type
	 * @return a constructor function
	 * @throws IllegalArgumentException if the type is not known
	 */
	public static Function<String, DataNodeType<?>> getConstructor(String type) {
		if (! isRegistered(type))
			throw new IllegalArgumentException("type '" + type + "' is unknown");
		return constructors.get(type);
	}


	/**
	 * Returns true if a data (node) type was registered for this specific data
	 * type, and false otherwise.
	 * 
	 * @param type a data type
	 * @return true or false
	 */
	public static boolean isRegistered(String type) {
		return type == null ? false : constructors.containsKey(type);
	}

}
