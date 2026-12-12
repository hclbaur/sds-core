package be.baur.sds.types;

import java.util.function.Function;

/**
 * A <code>BinaryNodeType</code> defines an SDA node with a binary value in MIME
 * base64 encoding. Note that its length is counted in number of bytes rather
 * than characters.
 */
public final class BinaryNodeType extends CharacterNodeType <byte[]> {


	/**
	 * Creates a binary node type with the specified name.
	 * 
	 * @param name a valid node name
	 * @throws IllegalArgumentException if the name is invalid
	 */
	public BinaryNodeType(String name) {
		super(name);
	}
	

	@Override
	public String getDataType() {
		return DataType.BINARY.getName();
	}
	
	
	@Override
	public Function<String, byte[]> getDataTypeConstructor() {
		return DataType.BINARY.getConstructor();
	}
	
	
	/**
	 * Returns the length of the supplied binary in bytes.
	 */
	@Override
	public int valueLength(byte[] value) {
		return value.length;
	}
}
