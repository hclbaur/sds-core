package be.baur.sds;

import java.io.File;
import java.io.IOException;
import java.io.Reader;
import java.util.regex.Pattern;

import be.baur.sda.io.FileParseException;
import be.baur.sds.parser.SDSParseException;
import be.baur.sds.parser.SDSParser;

/**
 * This class defines static constants and utility methods.
 */
public final class SDS {
	
	private SDS() {} // cannot construct this


	/*
	 * Parser related fields and methods
	 */
	
	private static final SDSParser PARSER = new SDSParser(); // singleton parser

	/**
	 * Creates a schema from a character input stream in SDS format, using the
	 * default SDS parser.
	 * 
	 * @param input an input stream
	 * @return a schema
	 * @throws IOException       if an I/O operation failed
	 * @throws SDSParseException if an SDS parse exception occurs
	 * @see SDSParser
	 */
	public static Schema parse(Reader input) throws IOException, SDSParseException {
		return PARSER.parse(input);
	}


	/**
	 * Creates a schema from an input file in SDS format (assuming UTF-8 encoding),
	 * using the default SDS parser.
	 * 
	 * @param file an input file
	 * @return a schema
	 * @throws IOException        if an I/O operation failed
	 * @throws FileParseException if an SDS parsing error occurs
	 */
	public static Schema parse(File file) throws IOException, FileParseException {
		return PARSER.parse(file);
	}


	private static final Pattern IDPATTERN = Pattern.compile("_*[A-Za-z][A-Za-z0-9_.-]*");
	/**
	 * Returns true only if the supplied name is a valid SDS Identifier, which can
	 * be thought of as a simplified XML NCName.
	 * 
	 * @param name a node name
	 * @return true or false
	 */
	public static boolean isIdentifier(String name) {

		if (name == null || name.isEmpty())
			return false;
		return IDPATTERN.matcher(name).matches();
	}


//	/** Convenience method that throws an exception if the argument is null.
//	 * 
//	 * @param obj the argument to check
//	 * @param msg the exception message
//	 * @return the original argument
//	 */
//	public static <T> T requireNonNull(T obj, String msg) {
//	    if (obj == null)
//	    	throw new IllegalArgumentException(msg);
//	    return obj;
//	}
}
