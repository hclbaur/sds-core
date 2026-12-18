package be.baur.sds.parser;

import java.io.IOException;
import java.io.Reader;
import java.util.HashSet;
import java.util.regex.Pattern;
import java.util.regex.PatternSyntaxException;

import be.baur.sda.DataNode;
import be.baur.sda.Node;
import be.baur.sda.SDA;
import be.baur.sda.io.ParseException;
import be.baur.sda.io.Parser;
import be.baur.sds.AnyNodeType;
import be.baur.sds.Component;
import be.baur.sds.DataNodeType;
import be.baur.sds.NodeType;
import be.baur.sds.Schema;
import be.baur.sds.common.Interval;
import be.baur.sds.common.NaturalInterval;
import be.baur.sds.model.ChoiceGroup;
import be.baur.sds.model.ModelGroup;
import be.baur.sds.model.SequenceGroup;
import be.baur.sds.model.UnorderedGroup;
import be.baur.sds.types.CharacterNodeType;
import be.baur.sds.types.ComparableNodeType;
import be.baur.sds.types.DataType;


/**
 * This is the default SDS parser; used to read and parse SDS content to create
 * a {@code Schema}. For example, when processing the following input:
 * 
 * <pre>
 * schema { 
 *    node "greeting" { 
 *       node "message" { type "string" } 
 *    }
 * }
 * </pre>
 * 
 * the parser returns a <code>Schema</code> describing a SDA node named
 * 'greeting' with a single child node 'message' and a string value, like:
 * 
 * <pre>
 * greeting { 
 *    message "hello world" 
 * }
 * </pre>
 * 
 * @see Schema
 */
public final class SDSParser implements Parser<Schema> {

	private static final String A_NODE_IS_EXPECTED = "a '%s' node is expected";
	private static final String A_NODE_MUST_HAVE = "a '%s' node must have %s";

	//private static final String COMPONENT_NAME_UNEXPECTED = "component name '%s' is not expected";
	private static final String COMPONENT_NAME_EXPECTED = "a name is expected for component '%s'";
	//private static final String COMPONENT_NOT_ALLOWED = "component '%s' is not allowed here";
	private static final String COMPONENT_INCOMPLETE = "component '%s' is incomplete";
	private static final String COMPONENT_DUPLICATE = "component name '%s' is already used";
	private static final String COMPONENT_UNKNOWN = "component '%s' is unknown";

	private static final String ATTRIBUTE_NOT_SINGULAR = "attribute '%s' can occur only once";
	private static final String ATTRIBUTE_NOT_ALLOWED = "attribute '%s' is not allowed here";
	private static final String ATTRIBUTE_UNKNOWN = "attribute '%s' is unknown";
	private static final String ATTRIBUTE_MISSING = "attribute '%s' is missing";
	private static final String ATTRIBUTE_EMPTY = "attribute '%s' is empty";
	private static final String ATTRIBUTE_INVALID = "%s '%s' is invalid; %s";

	private static final String GROUP_IS_UNKNOWN = "named %s '%s' is unknown";
	private static final String GROUP_NAME_INVALID = "'%s' is not a valid group name";
	private static final String GROUP_NAME_NOT_ALLOWED = "a group name ('%s') is not allowed here";
	private static final String GROUP_REFERENCE_NOT_ALLOWED = "a group reference is not allowed here";
	
	private static final String TYPE_IS_UNKNOWN = "type '%s' is unknown";
	private static final String NODE_NAME_INVALID = "'%s' is not a valid node name";


	/**
	 * Creates a schema from a character input stream in SDS format.
	 * 
	 * @return a schema
	 * @throws IOException       if an I/O operation failed
	 * @throws SDSParseException if an SDS parse exception occurs
	 */
	@Override
	public Schema parse(Reader input) throws IOException, SDSParseException {

		DataNode sds = null;
		try {
			sds = SDA.parse(input);
		} catch (ParseException e) {
			throw new SDSParseException(null, e);
		}
		return parse(sds);
	}


	/**
	 * Creates a schema from an SDA node representing a schema (what an SDA parser
	 * returns upon processing an input stream in SDS format).
	 * 
	 * @param sds a node with a schema definition
	 * @return a {@link Schema}
	 * @throws SDSParseException if an SDS parse exception occurs
	 */
	public static Schema parse(DataNode sds) throws SDSParseException {
		/* The program flow is as follows:
		 * parse()
		 *    parseComponent()
		 *	     parseModelGroup() -> ModelGroup
		 *	     or parseGroupReference() -> ModelGroup
		 *	     or parseNodeType() -> (Data)NodeType
		 *	     or parseTypeReference() -> (Data)NodeType
		 *	     or parseComponent() -> Component
		 *    -> Component
		 * -> Schema
		 */ 
		 
		if (! sds.getName().equals(Schema.TAG))
			throw exception(sds, A_NODE_IS_EXPECTED, Schema.TAG);

		if (! sds.isParent()) // a schema must have components
			throw exception(sds, A_NODE_MUST_HAVE, sds.getName(), "components");
		
		// a schema must not have attributes
		var att = sds.get(n -> n.isLeaf());
		if (att != null) {
			if (Attribute.get(att.getName()) == null)
				throw exception(att, ATTRIBUTE_UNKNOWN, att.getName());
			throw exception(att, ATTRIBUTE_NOT_ALLOWED, att.getName());
		}

		// parse all components, and add them to the schema
		Schema schema = new Schema();
		HashSet<String> uniq = new HashSet<>(); // used to detect duplicate component names
		
		for (var node : sds.getAll(n -> ! n.isLeaf())) { // leaf check currently redundant
			
			if (! uniq.add(node.getValue())) // duplicate component name
				throw exception(node, COMPONENT_DUPLICATE, node.getValue());
			
			schema.add(parseComponent(node, sds, false));
		}

		return schema;
	}


	/**
	 * This method parses an SDA node representing an SDS component, and returns a
	 * Component (NodeType or ModelGroup) which in turn may contain other components
	 * or model groups. It is called by parse, parseType- and parseGroupReference,
	 * and by ParseComponent itself. A shallow parse means that no child nodes are
	 * parsed, which is used in the parsing of type references.
	 * 
	 * @param sds     a schema component
	 * @param root    the schema root
	 * @param shallow if true, child nodes are not parsed
	 * @returns a {@link Component} (NodeType or ModelGroup)
	 */
	private static Component parseComponent(DataNode sds, DataNode root, boolean shallow) throws SDSParseException {
		/*
		 * Whatever we get must be a valid component, and contain attributes, types
		 * and/or model groups. This method is called recursively and must deal with
		 * every possible component. Components in the schema root should always have a
		 * name (identity), so they can be referenced later.
		 */

		// all components must have a known name tag
		if (Components.get(sds.getName()) == null)
			throw exception(sds, COMPONENT_UNKNOWN, sds.getName());
		
		// model groups in the schema root should always have a name (identity)
		//if (sds.getParent() == root && ModelGroup.TAGS.contains(sds.getName()) && sds.getValue().isEmpty())
		if (sds.getParent() == root && sds.getValue().isEmpty())
			throw exception(sds, COMPONENT_NAME_EXPECTED, sds.getName());
		
		// global components must never a multiplicity attribute, others may have one
		var occurs = getAttribute(sds, Attribute.OCCURS, sds.getParent() == root ? null : false);

		if (! sds.isParent()) // components must have attributes and/or child components
			throw exception(sds, COMPONENT_INCOMPLETE, sds.getName());
		
		for (var node : sds.getAll(n -> n.isLeaf()))
			if (Attribute.get(node.getName()) == null) // attributes must have a known name tag
				throw exception(node, ATTRIBUTE_UNKNOWN, node.getName());
		
		/*
		 * A component can be many things, and this method will handle them all:
		 * - a node type with or without data type, with or without child components
		 * - an "any type": a node type with data type "any" and without child components
		 * - a type reference, referring to a global type and without child components
		 * - a model group (sequence, unordered or choice) with child components
		 * - a group reference, referring to a global model group and without child components
		 */
		boolean isNodeType = sds.getName().equals(Components.NODE.tag); // will be false for a model group
		var childComponents = sds.getAll(n -> ! n.isLeaf()); // list of child components (skip attributes)
		Component component; // the component to be returned at the end of this method
		
		if (! isNodeType) { // component is a model group or a reference to one
			
			// type reference is forbidden in root, elsewhere it can be legitimate (in a reference)
			var type = getAttribute(sds, Attribute.TYPE, sds.getParent() == root ? null : false);	
			
			if (childComponents.isEmpty() && type != null) { // it is definitely a group reference
				component = parseGroupReference(sds, type, root);
			}
			else { // a model group, or a reference with child components (which is invalid)
				if (type != null) // in either case we do not allow a type attribute 
					throw exception(sds, ATTRIBUTE_NOT_ALLOWED, Attribute.TYPE.tag);
				component = parseModelGroup(sds, root);
			}
		}
		else {  // component is a node type (of any kind) or a reference to one
			
			var type = getAttribute(sds, Attribute.TYPE, childComponents.isEmpty());
			boolean isAnyType = (type == null) ? false : type.getValue().equals(AnyNodeType.NAME);
			boolean isDataType = (type == null) ? false : DataType.isRegistered(type.getValue());
			
			if (isAnyType) { // an any type cannot have components or attributes (except TYPE and OCCURS)
				
				if (! childComponents.isEmpty())
					throw exception(sds, ATTRIBUTE_INVALID, Attribute.TYPE.tag, AnyNodeType.NAME, "node defines content");
				
				var att = sds.get(n -> n.isLeaf() && 
					! (n.getName().equals(Attribute.OCCURS.tag) || n.getName().equals(Attribute.TYPE.tag)));
				if (att != null)
					throw exception(sds, ATTRIBUTE_NOT_ALLOWED, att.getName());
				
				String name = sds.getValue();  // a name is optional, but if there is one it must be valid
				if (! name.isEmpty() && ! SDA.isNodeName(name))
					throw exception(sds, NODE_NAME_INVALID, name);
				
				component = new AnyNodeType(name);
			}
			
			else if (isDataType || type == null) // a known data type or a complex type
				component = parseNodeType(sds, type);
			
			else // component must be a type reference
				component = parseTypeReference(sds, type, root);
		}

		// we have a component, now set the (optional) multiplicity
		try {
			if (occurs != null)
				component.setMultiplicity(NaturalInterval.from(occurs.getValue()));
		} catch (IllegalArgumentException e) {
			throw exception(occurs, ATTRIBUTE_INVALID, Attribute.OCCURS.tag, occurs.getValue(), e.getMessage());
		}
		
		// and finally, recursively parse and add child components, if this is not a shallow parse
		if (! shallow)
			for (var node : childComponents)
				component.add(parseComponent(node, root, false));

		return component;
	}


	/**
	 * This method is called by parseComponent() to parse a node representing a
	 * model group in SDS syntax. For example, a choice group:
	 * 
	 * <pre>
	 * choice {
	 *     occurs "0..1"
	 *     node "firstname" { type "string" }
	 *     node "lastname" { type "string" }
	 * }
	 * </pre>
	 * 
	 * @param grp a schema group
	 * @param root the schema root
	 * @returns a {@link ModelGroup}
	 */
	private static ModelGroup parseModelGroup(DataNode grp, DataNode root) throws SDSParseException {
		/*
		 * Preconditions: the caller (parseComponent) has already verified that this
		 * component has a valid tag, attributes with valid tags only, and one or more
		 * child components.
		 * Postcondition: the caller will set the multiplicity on the returned group
		 * and recursively parse and add all child components.
		 */
		
		final String grptag= grp.getName(), grpname = grp.getValue();
		
		// model groups are not allowed to have names (except in the schema root)
		if (grp.getParent() != root && ! grpname.isEmpty())
			throw exception(grp, GROUP_NAME_NOT_ALLOWED, grpname);
		
		// if we have a group name, it must be a valid one
		if (! grpname.isEmpty() && ! ModelGroup.isName(grpname))
			throw exception(grp, GROUP_NAME_INVALID, grpname);

		// model groups should not have attributes other than OCCURS
		var att = grp.get(n -> n.isLeaf() && ! n.getName().equals(Attribute.OCCURS.tag));
		if (att != null)
			throw exception(grp, ATTRIBUTE_NOT_ALLOWED, att.getName());

		// in a model group, there must be at least two components
		if (grp.getAll(n -> ! n.isLeaf()).size() < 2)
			throw exception(grp, COMPONENT_INCOMPLETE, grptag);

		ModelGroup mgroup;

		switch (Components.get(grp.getName())) {
			case GROUP		: mgroup = new SequenceGroup(); break;
			case CHOICE		: mgroup = new ChoiceGroup(); break;
			case UNORDERED	: mgroup = new UnorderedGroup(); break;
			default: // if we get here we forgot to add and/or implement a new model group type
				throw new AssertionError("Model group '" + grptag + "' not implemented?");
		}
		
		if (! grpname.isEmpty()) // exclude anonymous group
			mgroup.setGroupName(grpname); // name was validated earlier
		
		return mgroup;
	}


	/**
	 * This method is called by parseComponent() to parse a node representing a
	 * model group reference in SDS syntax. For example, a choice group reference:
	 * 
	 * <pre>
	 * choice {
	 *     type "named_choice" occurs "0..1"
	 * }
	 * </pre>
	 * 
	 * where "named_choice" is a previously defined global model group. Unlike a
	 * model group a reference has no child components.
	 * 
	 * @param grp  a schema group
	 * @param type a schema type
	 * @param root the schema root
	 * @returns a {@link ModelGroup}
	 */
	private static ModelGroup parseGroupReference(DataNode grp, DataNode type, DataNode root) throws SDSParseException {
		/*
		 * A model group reference is not a real component, but just a convenient
		 * shorthand way to refer to a global named model group in SDS notation. When we
		 * encounter one, we create a component from the named group it refers to. We
		 * also set the global type name, so that when rendering back to SDS, we can
		 * recreate the correct reference.
		 * 
		 * Preconditions: the caller (parseComponent) has already verified that this
		 * node has a valid tag, no child components, only attributes with valid tags,
		 * and that there is a type attribute (e.g. type is not null). Postcondition:
		 * the caller will set the multiplicity on the returned type.
		 */	

		// group references in the schema root are not allowed
		if (grp.getParent() == root)
			throw exception(grp, GROUP_REFERENCE_NOT_ALLOWED);
		
		// group references are not allowed to have names
		if (! grp.getValue().isEmpty())
			throw exception(grp, GROUP_NAME_NOT_ALLOWED, grp.getValue());

		// group references should not have attributes other than TYPE and OCCURS
		var att = grp.get( n -> n.isLeaf() && 
			! ( n.getName().equals(Attribute.TYPE.tag) || n.getName().equals(Attribute.OCCURS.tag)) 
		);	
		if (att != null)
			throw exception(grp, ATTRIBUTE_NOT_ALLOWED, att.getName());
		
		// search the schema root for the referenced (named) model group
		DataNode refGroup = null; 
		final String groupType = grp.getName(), typeName = type.getValue();
		for (var g : root.getAll(n -> ! n.isLeaf() && groupType.equals(n.getName()))) {
			if ( typeName.equals(g.getValue()) ) refGroup = g;
		}

		if (refGroup == null)
			throw exception(type, GROUP_IS_UNKNOWN, grp.getName(), type.getValue());
		
		/*
		 * If we get here, we can parse the referenced group into a new component, but
		 * this poses a problem for circular references. If we keep on adding groups
		 * that reference themselves or each other, we will ultimately run into a stack
		 * overflow. In order to support recursive references, we do not parse any child
		 * nodes in this component, but use a late binding technique to return them when
		 * they are referenced. For details see ModelGroup.nodes() and isParent().
		 */
		Component refComp = parseComponent(refGroup, root, true);
		refComp.setReference(type.getValue());
		return (ModelGroup) refComp; // safe cast, we know this is a model group reference
	}


	/**
	 * A reference refers to a previously defined global type. If the name is
	 * omitted, it is assumed to be equal to the name of the referenced type. In
	 * terms of SDS, the difference is this:<br>
	 * <br>
	 * <code>node "mobile" { type "phone" }</code> (explicitly named "mobile") <br>
	 * versus<br>
	 * <code>node { type "phone" }</code> (name will be "phone" as well)<br>
	 * <br>
	 * assuming that <code>phone</code> was defined as a global type.
	 * @param sds a schema component
	 * @param type a schema type attribute
	 * @param root the schema root
	 * @returns a {@link NodeType}
	 */
	private static NodeType parseTypeReference(DataNode sds, DataNode type, DataNode root) throws SDSParseException {
		/*
		 * A reference is not a real component, but just a convenient shorthand way to
		 * refer to a global type in SDS notation. When we encounter one, we create a
		 * component from the global type it refers to and set its name (if explicitly
		 * named). We also set the global type on this component, so that when rendering
		 * back to SDS, we can recreate the correct reference.
		 * 
		 * Preconditions: the caller (parseComponent) has already verified that this
		 * node has a valid tag, no child components, only attributes with valid tags,
		 * and that there is a type attribute (e.g. type is not null). Postcondition:
		 * the caller will set the multiplicity on the returned type.
		 */
		
		// search all node declarations in the schema root for the referenced type
		DataNode refNode = null;
		for (var cnode : root.getAll(n -> ! n.isLeaf() && n.getName().equals(Components.NODE.tag))) {
			if ( cnode.getValue().equals(type.getValue()) ) refNode = cnode;
		}
		if (refNode == null || refNode == sds) // referenced type not found or self-referencing
			throw exception(type, TYPE_IS_UNKNOWN, type.getValue());
		
		// the reference is valid, but it should not have attributes other than type and occurs
		var att = sds.get(n -> n.isLeaf() && ! ( n.getName().equals(Attribute.TYPE.tag) 
			||  n.getName().equals(Attribute.OCCURS.tag) ));
		
		if (att != null)
			throw exception(sds, ATTRIBUTE_NOT_ALLOWED, att.getName());
		
		/*
		 * If we get here, we can parse the referenced type into a new component, but
		 * this poses a problem for self- and circular referencing types. If we keep on
		 * adding types that reference themselves or each other, we will ultimately run
		 * into a stack overflow. In order to support recursive references, we do not
		 * parse any child nodes in the global type, but use a late binding technique to
		 * return them when they are referenced. For details see NodeType.nodes().
		 */
		
		// safe cast, we know it is a node type reference
		NodeType refNodeType = (NodeType) parseComponent(refNode, root, true);
		refNodeType.setReference(type.getValue());  // set the type we were created from
		
		// if a valid name is specified (different or equal to the type name) we set it
		String name = sds.getValue();
		if (! name.isEmpty()) {
			if (! SDA.isNodeName(name))
				throw exception(sds, NODE_NAME_INVALID, name);
			refNodeType.setTypeName(name);
		}
		
		return refNodeType;
	}


	/**
	 * This method is called from parseComponent() to create a NodeType from an SDS
	 * type definition, for both simple and complex types. The type parameter must
	 * be a valid data type attribute, or null for node types with node content only.
	 * @param sds a schema component
	 * @param type a schema type attribute
	 * @returns a {@link NodeType}
	 */
	private static NodeType parseNodeType(DataNode sds, DataNode type) throws SDSParseException {
		/*
		 * Preconditions: the caller has already verified this node has a valid tag, 
		 * and that all attributes have valid tags as well. This method is NOT called
		 * for an AnyNodeType.
		 * Postcondition: the caller will set the multiplicity on the returned type.
		 */

		String name = sds.getValue(); // a name is required and should be valid
		if (name.isEmpty())
			throw exception(sds, COMPONENT_NAME_EXPECTED, sds.getName());
		if (!SDA.isNodeName(name))
			throw exception(sds, NODE_NAME_INVALID, name);
		
		/*
		 * If type is null, it is a complex type without a data type, so data type
		 * validations do not apply. The only attribute allowed in a complex type is
		 * OCCURS, so we do check that before we return a node type.
		 */
		if (type == null) {
			var att = sds.get(n -> n.isLeaf() && ! n.getName().equals(Attribute.OCCURS.tag) );
			if (att != null)
				throw exception(sds, ATTRIBUTE_NOT_ALLOWED, att.getName());
			return new NodeType(name); // remaining code does not apply in this case
		}
		
		/*
		 * Get a data node type of the requested data type and handle remaining attributes.
		 */
		DataNodeType<?> dnt = DataNodeType.getConstructor(type.getValue()).apply(name);
		
		// Set the optional null-ability.
		var nullable = getAttribute(sds, Attribute.NULLABLE, false);
		if (nullable != null) 
			switch(nullable.getValue()) {
				case "true" : dnt.setNullable(true); break;
				case "false" : dnt.setNullable(false); break;
				default : throw exception(nullable, ATTRIBUTE_INVALID, 
					Attribute.NULLABLE.tag, nullable.getValue(), "must be 'true' or 'false'");
		}
		
		// Set the optional pattern.
		var regexp = getAttribute(sds, Attribute.PATTERN, false);
		if ( regexp != null) 
		try { 
			dnt.setPattern( Pattern.compile(regexp.getValue()) ); 
		} catch (PatternSyntaxException e) {
			throw exception(regexp, 
				ATTRIBUTE_INVALID, Attribute.PATTERN.tag, regexp.getValue(), e.getMessage());
		}
		
		// Set the length (only allowed on character data types).
		var length = getAttribute(sds, Attribute.LENGTH, dnt instanceof CharacterNodeType ? false : null);
		if (length != null) {
			try {
				NaturalInterval interval = NaturalInterval.from(length.getValue());
				((CharacterNodeType<?>) dnt).setLength(interval);
			} catch (IllegalArgumentException e) {
				throw exception(length, ATTRIBUTE_INVALID, 
					Attribute.LENGTH.tag, length.getValue(), e.getMessage());
			}
		}
		
		// Set the value range (only allowed on comparable types)
		DataNode range = getAttribute(sds, Attribute.VALUE, dnt instanceof ComparableNodeType ? false : null);
		if (range != null) {
			var comparableType = (ComparableNodeType<?>) dnt;
			Interval<?> interval;
			try {	
				interval = Interval.from(range.getValue(), comparableType.getDataTypeConstructor());
			} catch (IllegalArgumentException e) {
				throw exception(range, 
					ATTRIBUTE_INVALID, Attribute.VALUE.tag, range.getValue(), e.getMessage());
			}
			comparableType.setInterval(interval);
		}
		
		return dnt;
	}

	
	/**
	 * This helper method gets a specific attribute from a component node.
	 * 
	 * @param sds is a schema node, with child nodes.
	 * @param att is the attribute we want to retrieve.
	 * @param req controls the behavior:<br>
	 *	when <em>true</em>, the attribute is required and an exception is thrown if absent.<br>
	 *	when <em>false</em>, the attribute is optional and <code>null</code> is returned if absent.<br>
	 *	when <em>null</em>, the attribute is forbidden and an exception is thrown if present.<br>
	 *	An exception is also thrown if more than one attribute is found or if it has an empty value.
	 * 
	 * @return {@link Node} or <code>null</code>, or
	 * @throws SDSParseException
	 */
	private static DataNode getAttribute(DataNode sds, Attribute att, Boolean req) throws SDSParseException {

		var alist = sds.getAll(n -> n.isLeaf() && n.getName().equals(att.tag) );
		
		int size = alist.size();
		if (size == 0) {
			if (req == null || req == false) return null;
			throw exception(sds, ATTRIBUTE_MISSING, att.tag);
		}
		if (req == null)
			throw exception(sds, ATTRIBUTE_NOT_ALLOWED, att.tag);
		
		var node = alist.get(0);
		if (node.getValue().isEmpty())
			throw exception(node, ATTRIBUTE_EMPTY, att.tag);
		if (size > 1)
			throw exception(node, ATTRIBUTE_NOT_SINGULAR, att.tag);
		
		return node;
	}
	
	
	/**
	 * Returns an SDS parse exception with an error node and formatted message.
	 * 
	 * @param node   the node where the error was found
	 * @param format a format message, and
	 * @param args arguments, as in {@link String#format}
	 * @return 
	 */
	private static SDSParseException exception(DataNode node, String format, Object... args) {
		return new SDSParseException(node, String.format(format, args));
	}
	
}
