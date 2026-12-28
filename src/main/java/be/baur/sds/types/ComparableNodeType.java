package be.baur.sds.types;

import java.util.Objects;

import be.baur.sds.DataNodeType;
import be.baur.sds.common.DataType;
import be.baur.sds.common.Interval;

/**
 * A {@code ComparableNodeType} defines an SDA node with a value that lies
 * within an interval and can be compared to other values of the same type. It
 * is used to implement the native integer, decimal and date(time) node types,
 * and can be used to add more exotic ones, like {@code GMonthDay}.
 */
public abstract class ComparableNodeType<T extends Comparable<? super T>> extends DataNodeType<T> {

	private Interval<T> interval;


	/**
	 * Creates a comparable node type with the specified name. The default interval
	 * is {@code (*..*)}, which means any value of the appropriate type is allowed.
	 * 
	 * @param name     a valid node name
	 * @param datatype a data type, not null
	 * @throws IllegalArgumentException if the name is invalid
	 */
	@SuppressWarnings("unchecked")
	public ComparableNodeType(String name, DataType<T> datatype) {
		super(name, datatype);
		// this is a safe cast because Interval.MIN_TO_MAX can be cast to any type
		this.interval = (Interval<T>) Interval.MIN_TO_MAX; // default interval is (*..*)
	}
	
	
	/**
	 * Returns the interval of allowed values; the default value is {@code (*..*)}.
	 * 
	 * @return an interval, never null
	 */
	public final Interval<T> getInterval() {
		return (Interval<T>) interval;
	}


	/**
	 * Sets the interval of allowed values.
	 * 
	 * @param interval an interval, not null
	 */
	public final void setInterval(Interval<T> interval) {
		this.interval = Objects.requireNonNull(interval, "interval must not be null");
	}

	
	/**
	 * Sets the interval of allowed values from a string in interval notation. The
	 * supplied interval must be valid and appropriate for the value type of this
	 * class.
	 * 
	 * @implSpec this method calls {@link #setInterval}
	 * @see Interval
	 * @param interval an interval, not null
	 * @throws IllegalArgumentException if the interval is invalid or inappropriate
	 */
	public final void setInterval(String interval) {
		Objects.requireNonNull(interval, "interval must not be null");
		setInterval(Interval.from(interval, getDataType().getConstructor()));
	}
}
