package test.validation;

import java.util.Iterator;

import be.baur.sda.DataNode;
import be.baur.sda.SDA;
import be.baur.sds.SDS;
import be.baur.sds.validation.Validator;
import be.baur.sds.validation.Validator.Errors;
import test.Test;

public final class DataTypes {

	/* 
	 * Parsing and validation of simple types with facets.
	 */
	public static void main(String[] args) throws Exception {

		Test t = new Test(s -> {
			return s;
		});
		

		DataNode doc = SDA.parse(Test.getResourceFile("/datatypes.sda"));
		Validator validator = SDS.parse(Test.getResourceFile("/datatypes.sds")).newValidator();
		
		Errors errors = validator.validate(doc);
		//for (Error error : errors) System.out.println(error.toString());
		Iterator<?> e = errors.iterator();
		
		t.s("F01", e.next() + "", "/datatypes/fail/integer[1]: value 'a' is invalid for type integer: For input string: \"a\"");
		t.s("F02", e.next() + "", "/datatypes/fail/integer[2]: value '0.0' is invalid for type integer: For input string: \"0.0\"");
		t.s("F03", e.next() + "", "/datatypes/fail/integer[3]: value '-2' is not inclusive");
		t.s("F04", e.next() + "", "/datatypes/fail/integer[4]: value '2' is not inclusive");
		t.s("F05", e.next() + "", "/datatypes/fail/integer[5]: value '-3' subceeds the minimum of -2");
		t.s("F06", e.next() + "", "/datatypes/fail/integer[6]: value '3' exceeds the maximum of 2");
		t.s("F07", e.next() + "", "/datatypes/fail/integer[7]: empty value not allowed; 'integer' is not nullable");		
		
		t.s("F10", e.next() + "", "/datatypes/fail/decimal[1]: value '-2.0' is not inclusive");
		t.s("F11", e.next() + "", "/datatypes/fail/decimal[2]: value '2.0' is not inclusive");
		t.s("F12", e.next() + "", "/datatypes/fail/decimal[3]: value '-3.0' subceeds the minimum of -2.0");
		t.s("F13", e.next() + "", "/datatypes/fail/decimal[4]: value '3.0' exceeds the maximum of 2.0");
		t.s("F14", e.next() + "", "/datatypes/fail/decimal[5]: empty value not allowed; 'decimal' is not nullable");
		t.s("F15", e.next() + "", "/datatypes/fail/decimal[6]: value 'NaN' is invalid for type decimal: unsupported or non-numeric format (NaN)");
		t.s("F16", e.next() + "", "/datatypes/fail/decimal[7]: value '1e309' is invalid for type decimal: not a number or infinite (1e309)");
		
		t.s("F08", e.next() + "", "/datatypes/fail/boolean[1]: value 'TRUE' is invalid for type boolean: either true or false is expected");
		t.s("F08", e.next() + "", "/datatypes/fail/boolean[2]: value 'FALSE' is invalid for type boolean: either true or false is expected");
		t.s("F08", e.next() + "", "/datatypes/fail/boolean[3]: value '0' is invalid for type boolean: either true or false is expected");
		t.s("F08", e.next() + "", "/datatypes/fail/boolean[4]: value '1' is invalid for type boolean: either true or false is expected");
		t.s("F08", e.next() + "", "/datatypes/fail/boolean[5]: empty value not allowed; 'boolean' is not nullable");
		
		t.s("F99", e.hasNext() + "", "false");
	}
}
