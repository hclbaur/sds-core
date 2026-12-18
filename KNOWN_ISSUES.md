# KNOWN_ISSUES

## Critical Findings

C1. [FIXED] **`Schema.verify()` never reports invalid schemas**
   - Location: `Schema.java:85-92`
   - `verify()` catches every exception, prints a stack trace, and returns normally, contrary to its Javadoc and declared `SDSParseException`.
   - A manually constructed invalid schema will therefore appear valid.
   - Catch `SDSParseException` and rethrow it; catch unexpected exceptions only for diagnostics or convert them appropriately.

C2. [FIXED] **Nullable comparable and Boolean values are rejected**
   - Location: `Validator.java:274-305`
   - Empty values bypass only the nullable check, then attempt to construct a typed value.
   - Empty values remain invalid for nullable `integer`, `decimal`, `date`, `datetime`, and `boolean` types.
   - `validateValue()` should immediately return success for an empty, nullable value.

C3. [FIXED] **Decimal validation accepts non-finite values**
   - Location: `DataType.java:68`
   - `Double.valueOf()` accepts `"NaN"`, `"Infinity"`, and `"-Infinity"`.
   - These values are generally outside finite decimal lexical/domain semantics.
   - Explicitly reject `NaN` and infinite values in `DECIMAL_CONSTRUCTOR`.

<<<<<<< Updated upstream
4. [FIXED] **Duplicate global names are silently accepted**
=======
C4. **Duplicate global names are silently accepted**
>>>>>>> Stashed changes
   - Location: `SDSParser.java:100-106`
   - Global node types and model groups are added without uniqueness checks.
   - References may resolve to an arbitrary/last matching declaration, making parser behavior ambiguous.
   - Reject duplicate global type or group names at schema parse time.

C5. **Custom data-type registration mechanisms are inconsistent**
   - Location: `DataType.java:139-150`, `DataNodeType.java:135-147`, `SDSParser.java:171-183`
   - Registering a custom type through `DataType.register()` makes it known to `DataType` but not `DataNodeType`.
   - Registering it through `DataNodeType.register()` makes it known in the wrong direction for parser type detection.
   - The parser must use one authoritative registry or the two registries must be synchronized.

C6. **`ComparableNodeType` permits a range of the wrong type**
   - Location: `ComparableNodeType.java:47-49`
   - `setInterval(Interval<?>)` accepts intervals whose value type differs from `T`.
   - This can result in `ClassCastException` or incorrect comparisons.
   - Change the API to `setInterval(Interval<T>)` and keep the stored range strongly typed.

C7. **Recursive model-group references can overflow the stack**
   - Location: `ModelGroup.java:107-117`, `Validator.java:765-802`
   - `nodes()` and `expectedTypes()` follow late-bound group references recursively.
   - Direct or indirect group-reference cycles can recurse indefinitely during validation/error reporting.
   - Add cycle detection to reference traversal and validation diagnostics.

## High-Severity Findings

H1. **User-provided regex patterns may cause catastrophic backtracking**
   - Location: `SDSParser.java:228-234`, `Validator.java:301-303`
   - SDS schemas are allowed to contain arbitrary regular expressions compiled for validation.
   - Invalid or untrusted schemas can therefore introduce CPU-exhaustion/ReDoS behavior.
   - Document the trust requirement or impose timeout/complexity restrictions; Java’s standard regex engine provides no built-in timeout.

H2. **Public static registries are not thread-safe**
   - Location: `DataType.java:115-150`, `DataNodeType.java:109-147`
   - Both registries use unsynchronized `HashMap` implementations.
   - Concurrent registration or lookup can corrupt internal state or produce nondeterministic results.
   - Make them immutable after initialization or guard access with synchronization/COW structures.

H3. **Late-bound reference caches are race-prone**
    - Location: `NodeType.java:23,80-98`, `ModelGroup.java:26,112-132`
    - `refType` and `refGroup` are mutable caches used by concurrent validator calls.
    - Concurrent schema validation is documented as thread-safe, but cache initialization is unsynchronized.
    - Mark caches `volatile`, synchronize initialization, or resolve references eagerly.

H4. **The demo lacks argument validation**
    - Location: `demo.java:12-16`
    - Missing command-line arguments throw low-level `ArrayIndexOutOfBoundsException`.
    - Validate `args.length == 2` and print usage before parsing.

## Medium-Severity Findings

M1. **Javadoc contains incorrect or incomplete documentation**
    - Location: `Schema.java:79-83`, `NaturalInterval.java:41-49`, `Interval.java:58-67`
    - `Schema.verify()` has a misleading “to to” phrase and contradicts its implementation.
    - Private constructor documentation uses `/* ... */`, so parameters and throws are absent from generated Javadoc.
    - `ChoiceGroup` examples, `NaturalInterval`, and `Interval` should be reviewed for `@return` and `@throws` completeness.

M2. **Public API is too permissive in interval setters**
    - Location: `ComparableNodeType.java:47-49`
    - The wildcard interval parameter weakens compile-time type safety.
    - See finding C6.

M3. **Public mutable fields reduce encapsulation**
    - Location: `NaturalInterval.java:35-38`, `Interval.java:50-55`
    - Although immutable internally, public final fields expose implementation details and make future evolution harder.
    - Consider getter methods while retaining fields only for compatibility.

## Low-Severity Findings

L1. **`CopyOnWriteArrayList` is inappropriate for unordered validation**
    - Location: `Validator.java:599-601`
    - It performs copying on every removal despite validation using one thread.
    - Use `ArrayList` or `LinkedHashSet` to reduce allocation and copy overhead.

L2. **The interval regex implementation is unnecessarily obscure**
    - Location: `Interval.java:43-47`
    - `LB`, `RB`, and character-class concatenation are difficult to audit.
    - Replace it with an explicit, readable regex or separate parsing of bracket/type and limits.

L3. **There are stale/debug comments and leftover disabled code**
    - Location: `NodeType.java:64-72`, `ModelGroup.java:121-124`, `Validator.java:391-438`
    - Debug comments and commented-out implementations obscure production logic.
    - Remove obsolete code and retain only comments explaining non-obvious algorithms.

L4. **The demo class violates Java naming conventions**
    - Location: `demo.java:10`
    - Public Java types should use PascalCase.
    - Rename `demo` to `Demo`.
