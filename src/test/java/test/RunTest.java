package test;

import junit.framework.TestCase;

public final class RunTest extends TestCase {

    public void testAll() throws Exception  {
        RunTest.main(new String[]{});
    }

	public static void main(String[] args) throws Exception {

		System.out.print("\nNaturalIV   : ");
		test.TestNaturalInterval.main(args);
		
		System.out.print("\nIntegerIV   : ");
		test.TestIntervalInteger.main(args);
		
		System.out.print("\nDecimalIV   : ");
		test.TestIntervalDecimal.main(args);
		
		System.out.print("\nDateTimeIV  : ");
		test.TestIntervalDateTime.main(args);
		
		System.out.print("\nDateIV      : ");
		test.TestIntervalDate.main(args);
		
		System.out.print("\nGMonthDayIV : ");
		test.TestIntervalGMonthDay.main(args);
		
		System.out.print("\nSDSParser   : ");
		test.TestSDSParser.main(args);
		
		System.out.print("\nSDSTypes    : ");
		test.TestSDSTypes.main(args);
		
		System.out.print("\nContacts    : ");
		test.validation.Contacts.main(args);
		
		System.out.print("\nAddressbook : ");
		test.validation.Addressbook.main(args);
		
		System.out.print("\nChoices     : ");
		test.validation.Choices.main(args);
		
		System.out.print("\nGroups      : ");
		test.validation.Groups.main(args);

		System.out.print("\nUnordered   : ");
		test.validation.Unordered.main(args);
		
		System.out.print("\nRussianDoll : ");
		test.validation.RussianDolls.main(args);
		
		System.out.print("\nCartesian   : ");
		test.validation.Cartesian.main(args);
		
		System.out.print("\nDataTypes   : ");
		test.validation.DataTypes.main(args);
	}
}
