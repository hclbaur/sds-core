import java.io.File;

import be.baur.sda.DataNode;
import be.baur.sda.SDA;
import be.baur.sds.SDS;
import be.baur.sds.Schema;

public class demo {

	public static void main(String[] args) throws Exception {
		
		if (args.length < 2) {
			System.err.println("Usage: two arguments are expected; an SDS and SDA file.");
			System.exit(1);
		}
		Schema schema = SDS.parse(new File(args[0]));
		DataNode root = SDA.parse(new File(args[1]));
		
		var errors = schema.newValidator().validate(root);
		if (! errors.isEmpty()) {
			errors.forEach(error -> System.out.println(error.toString()));
			return;
		}

		for (var contact : root.getAll("contact")) {
			
			var name = contact.get("firstname");
			var numbers = contact.getAll("phonenumber");
			
			System.out.println(name.getValue() + " has " + numbers.size() + " phone number(s).");
			
			int i = 0; 	for (var number : numbers) {
				System.out.println("  Number " + ++i + ": " + number.getValue());
			}
		}
	}
}
