package dev.zeddevstuff.crafted.parsing;

import dev.zeddevstuff.crafted.mvvm.componentmodel.INotifyPropertyChanged;
import dev.zeddevstuff.crafted.ui.CraftedElement;
import dev.zeddevstuff.crafted.ui.ITemplateConsumer;
import dev.zeddevstuff.crafted.ui.UIContext;
import dev.zeddevstuff.crafted.ui.elements.Template;

public class UIDocumentBuilder
{
	public static CraftedElement buildTree(UIContext ctx, ParsedNode rootNode)
	{
		return buildElementRecursive(ctx, rootNode);
	}
	public static CraftedElement buildTree(UIContext ctx, ParsedNode rootNode, INotifyPropertyChanged dataContext)
	{
		if(dataContext == null)
			return buildTree(ctx, rootNode);
		ctx.pushObjectContext(dataContext);
		try
		{
			return buildElementRecursive(ctx, rootNode);
		}
		finally
		{
			ctx.popObjectContext();
		}
	}
	public static CraftedElement buildTreeWithDefaultContext(UIContext ctx, ParsedNode rootNode, INotifyPropertyChanged defaultContext)
	{
		if(defaultContext == null)
			return buildTree(ctx, rootNode);
		ctx.pushDefaultObjectContext(defaultContext);
		try
		{
			var root = buildElementRecursive(ctx, rootNode);
			if(root != null)
				root.setDefaultBindingContext(defaultContext);
			return root;
		}
		finally
		{
			ctx.popDefaultObjectContext();
		}
	}
	public static CraftedElement buildTreeWithDefaultContext(UIContext ctx, ParsedNode rootNode, INotifyPropertyChanged dataContext, INotifyPropertyChanged defaultContext)
	{
		if(defaultContext == null)
			return buildTree(ctx, rootNode, dataContext);
		ctx.pushDefaultObjectContext(defaultContext);
		ctx.pushObjectContext(dataContext);
		try
		{
			var root = buildElementRecursive(ctx, rootNode);
			if(root != null)
				root.setDefaultBindingContext(defaultContext);
			return root;
		}
		finally
		{
			ctx.popObjectContext();
			ctx.popDefaultObjectContext();
		}
	}
	private static CraftedElement buildElement(UIContext ctx, ParsedNode node)
	{
		return ctx.crafted.elements.createElement(ctx, node.tag(), node.attributes());
	}
	private static CraftedElement buildElementRecursive(UIContext ctx, ParsedNode node)
	{
		var element = buildElement(ctx, node);
		if(element instanceof ITemplateConsumer consumer)
		{
			consumer.setTemplateNodes(node.children());
			if(element instanceof Template)
				return null;
			return element;
		}
		for (var childNode : node.children())
		{
			var childElement = buildElementRecursive(ctx, childNode);
			element.addChild(childElement);
		}
		return element;
	}
}
