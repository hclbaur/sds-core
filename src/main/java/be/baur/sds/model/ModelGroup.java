package be.baur.sds.model;

import java.util.List;
import java.util.Set;

import be.baur.sda.DataNode;
import be.baur.sda.Node;
import be.baur.sds.Component;
import be.baur.sds.SDS;
import be.baur.sds.parser.Attribute;
import be.baur.sds.parser.Components;

/**
 * This is the abstract superclass of all model groups.
 * 
 * @see SequenceGroup
 * @see ChoiceGroup
 * @see UnorderedGroup
 */
public abstract class ModelGroup extends Component {

	public static final Set<String> TAGS // all known model group tags to date
		= Set.of(Components.GROUP.tag, Components.CHOICE.tag, Components.UNORDERED.tag);

	private String groupName = ""; // the name of this group (default empty string for anonymous group)
	private ModelGroup refGroup = null; // the global named group this refers to, if any

	
	/**
	 * Returns the name of this group, or an empty string if it is an anonymous group.
	 * 
	 * @return the group name, never null, maybe empty
	 */
	public final String getGroupName() {
		return groupName;
	}

	
	/**
	 * Returns true if the supplied name is a valid group name. Group names are
	 * internal schema identifiers so naming is less restrictive than for node
	 * names.
	 * 
	 * @implSpec the current validation is based on {@link SDS#isIdentifier} .
	 * @param name the name to be validated
	 * @return true or false
	 */
	public static boolean isName(String name) {
		return SDS.isIdentifier(name);
	}


	/**
	 * Sets the name of this group. Group names are internal schema identifiers so
	 * naming is less restrictive than for node names. The current implementation
	 * uses the same rules as for XML QNames.
	 * 
	 * @param name the group name
	 * @throws IllegalArgumentException if the name is invalid
	 */
	public final void setGroupName(String name) {
		if (! isName(name)) 
			throw new IllegalArgumentException("invalid group name (" + name + ")");
		groupName = name;
	}
	

	/**
	 * Returns the effective minimum number of times that a group must occur within
	 * its context. Even when the formal multiplicity states that it is mandatory,
	 * empty content is valid if all of the alternatives are optional. For example,
	 * given a schema like
	 * 
	 * <pre>
	 * <code>
	 * node "person" {
	 *     group { 
	 *         node "firstname" { type "string" occurs "0..1" } 
	 *         node "lastname" { type "string" occurs "0..1" } 
	 *     }
	 * }
	 * </code>
	 * </pre>
	 * 
	 * the instance below is valid since both nodes may be omitted.
	 * 
	 * <pre>
	 * person { }
	 * </pre>
	 */
	@Override
	public int minOccurs() {
		
		if (this.get(n -> n.minOccurs() > 0) == null)
			return 0; // if a group has no mandatory components, it is optional
		return super.minOccurs(); // otherwise return the formal multiplicity
	}


	/*
	 * The following three methods overrides the super type method to handle type
	 * references. For a regular group, we just access the super type. But a group
	 * reference has no child nodes of its own; it is just a reference to a group in
	 * the schema. So we find that and treat its children as if they were our own.
	 * Obviously this does not constitute an actual parent-child relation, and might
	 * cause unexpected behavior at some point in the future.
	 */

	@Override /* handle type reference */
	public final List<Component> nodes() {
		
		if (getReference() == null)
			return super.nodes();
		if (refGroup == null) { // not bound yet, so get it from the schema root
			Node<?> schema = root(); // does not return a component
			refGroup = (ModelGroup) schema.get(g -> g instanceof ModelGroup && ((ModelGroup) g).getGroupName().equals(getReference()));
		}
		return refGroup.nodes();
	}



	@Override /* handle type reference, not sure if actually needed */
	public final boolean isParent() {
		
		//System.out.println("*** ModelGroup.isParent() called for " + getName() + " with reference " + getReference());
		if (getReference() == null) {
			return super.isParent();
		}
		if (refGroup == null) { // not bound yet, so get it from the schema root
			Node<?> schema = root(); // does not return a component
			refGroup = (ModelGroup) schema.get(g -> g instanceof ModelGroup && ((ModelGroup) g).getGroupName().equals(getReference()));
		}
		return refGroup.isParent();
	}


	@Override
	public final DataNode toSDA() {
		
		final var node = new DataNode(getName()); // group, choice or unordered
		
		// omit the name for a reference with the same name as the referenced group
		if (! ( getReference() != null && getGroupName().equals(getReference()) )) {
			node.setValue(getGroupName());
		}
		
		// render the type attribute for a group reference
		String reference = getReference();
		if (reference != null)
			node.add(new DataNode(Attribute.TYPE.tag, reference));
	
		// render the multiplicity if not default
		if (getMultiplicity().min != 1 || getMultiplicity().max != 1) 
			node.add(new DataNode(Attribute.OCCURS.tag, getMultiplicity().toString()));
		
		// render children, unless we are a group reference
		if (reference == null)
			for (var component : nodes())
				node.add(component.toSDA());

		return node;
	}

}
