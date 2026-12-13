package be.baur.sds.types;

import java.util.function.Function;

public interface GenericDataType<T> {

	Function<String, T> getConstructor();

}
