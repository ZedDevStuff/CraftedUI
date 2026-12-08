package dev.zeddevstuff.crafted.ui.elements;

import dev.zeddevstuff.crafted.Crafted;
import dev.zeddevstuff.crafted.Prop;
import dev.zeddevstuff.crafted.annotations.DefineElement;
import dev.zeddevstuff.crafted.annotations.Description;
import dev.zeddevstuff.crafted.mvvm.componentmodel.ObservableCollection;
import dev.zeddevstuff.crafted.parsing.ParsedNode;
import dev.zeddevstuff.crafted.parsing.UIDocumentBuilder;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.ITemplateConsumer;
import dev.zeddevstuff.crafted.ui.UIContext;

import java.util.Map;

@DefineElement("List")
@Description("Displays a list of items using a template for each item.")
public class List extends ScrollView implements ITemplateConsumer
{
	public final Prop<ObservableCollection<?>> items = registerProp(ObservableCollection.class, "items", null, this::parseItems);

	private ParsedNode templateNode;
	private ObservableCollection<?> observedItems;
	private final ObservableCollection.CollectionChangedListener itemsChangeListener = this::itemsChanged;

	public List(UIContext ctx, Map<String, String> attributes)
	{
		super(ctx, attributes);
		items.addListener((prop, oldValue, newValue) -> {
			stopObserving(oldValue);
			startObserving(newValue);
			refresh();
		});
	}

	private ObservableCollection<?> parseItems(String name, ObservableCollection<?> ignored)
	{
		var value = getBindingContext().getProperty(name).get();
		return value instanceof ObservableCollection<?> collection ? collection : null;
	}

	@Override
	public void setTemplateNodes(ParsedNode[] templateNodes)
	{
		if(templateNodes.length != 1)
			throw new IllegalArgumentException("List requires exactly one child template.");
		templateNode = templateNodes[0];
		startObserving(items.get());
		refresh();
	}

	private void startObserving(ObservableCollection<?> list)
	{
		if(list == null || list == observedItems)
			return;
		observedItems = list;
		list.addListener(itemsChangeListener);
	}

	private void stopObserving(ObservableCollection<?> list)
	{
		if(list == null || list != observedItems)
			return;
		list.removeListener(itemsChangeListener);
		observedItems = null;
	}

	private void itemsChanged()
	{
		refresh();
	}

	private void refresh()
	{
		if(templateNode == null)
			return;
		removeChildren(getChildren().toArray(new CraftedElement[0]));
		var list = items.get();
		if(list == null)
			return;
		for(var item : list)
		{
			var itemContext = hasContextOverrideInHierarchy() ? getBindingContext() : item;
			addChild(UIDocumentBuilder.buildTreeWithDefaultContext(ctx, templateNode, itemContext, getDefaultBindingContext()));
		}
	}

	@Override
	protected void copyExtraStateTo(CraftedElement clone)
	{
		if(clone instanceof List list && templateNode != null)
			list.setTemplateNodes(new ParsedNode[]{templateNode});
	}

	public static void register(Crafted crafted)
	{
		crafted.elements.registerElement(List.class, "List", List::new);
	}
}