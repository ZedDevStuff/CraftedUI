package dev.zeddevstuff.crafted.input;

import dev.zeddevstuff.crafted.input.events.*;
import dev.zeddevstuff.crafted.ui.CraftedElement;

import java.util.Collections;
import java.util.HashSet;
import java.util.Set;

public class InputHandler
{
	private CraftedElement rootElement = null;
	public void setRootElement(CraftedElement element) { rootElement = element; }
	private CraftedElement hoveredElement;
	public CraftedElement getHoveredElement() { return hoveredElement; }
	private float pointerX;
	private float pointerY;
	private boolean hasPointerPosition;
	public CraftedElement getTopmostElementUnderPointer()
	{
		return rootElement == null || !hasPointerPosition ? null : rootElement.findTopmostVisualAt(pointerX, pointerY);
	}
	private CraftedElement pressedElement;
	public CraftedElement getPressedElement() { return pressedElement; }
	private CraftedElement focusedElement;
	public CraftedElement getFocusedElement() { return focusedElement; }
	private final Set<Integer> pressedKeys = new HashSet<>();
	private KeyModifiers modifiers = new KeyModifiers(false, false, false);
	public KeyModifiers getModifiers() { return modifiers; }
	public boolean isKeyPressed(int keyCode) { return pressedKeys.contains(keyCode); }
	public Set<Integer> getPressedKeys() { return Collections.unmodifiableSet(pressedKeys); }
	public boolean isFocusedElementFirst()
	{
		var elements = focusableElements();
		return focusedElement != null && elements.length > 0 && focusedElement == elements[0];
	}
	public boolean isFocusedElementLast()
	{
		var elements = focusableElements();
		return focusedElement != null && elements.length > 0 && focusedElement == elements[elements.length - 1];
	}
	public void focusFirstElement()
	{
		var elements = focusableElements();
		setFocus(elements.length == 0 ? null : elements[0], null);
	}
	public void focusLastElement()
	{
		var elements = focusableElements();
		setFocus(elements.length == 0 ? null : elements[elements.length - 1], null);
	}
	private MouseButton pressedButton;
	public MouseButton getPressedButton() { return pressedButton; }

	private CraftedElement[] focusableElements()
	{
		if (rootElement == null) return new CraftedElement[0];
		return rootElement.findElements(e -> e.isFocusable() && !e.state.isDisabled());
	}

	private CraftedElement directionalTarget(CraftedElement current, int dirX, int dirY)
	{
		if (current == null || current.getLayout() == null) return null;
		var cur = current.getLayout();
		boolean horizontal = dirX != 0;
		float currentStart = horizontal ? cur.y : cur.x;
		float currentEnd = horizontal ? cur.y + cur.height : cur.x + cur.width;
		float currentCenter = horizontal ? cur.x + cur.width / 2f : cur.y + cur.height / 2f;
		CraftedElement alignedBest = null;
		float alignedDistance = Float.POSITIVE_INFINITY;
		float alignedOffset = Float.POSITIVE_INFINITY;
		CraftedElement fallbackBest = null;
		float fallbackScore = Float.POSITIVE_INFINITY;
		for (var candidate : focusableElements())
		{
			if (candidate == current) continue;
			var l = candidate.getLayout();
			if (l == null) continue;
			float candidateStart = horizontal ? l.y : l.x;
			float candidateEnd = horizontal ? l.y + l.height : l.x + l.width;
			float candidateCenter = horizontal ? l.x + l.width / 2f : l.y + l.height / 2f;
			float primaryDistance = (candidateCenter - currentCenter) * (horizontal ? dirX : dirY);
			if (primaryDistance <= 0) continue;

			float offset = Math.abs((candidateStart + candidateEnd) / 2f - (currentStart + currentEnd) / 2f);
			boolean aligned = candidateEnd >= currentStart && candidateStart <= currentEnd;
			if (aligned && (primaryDistance < alignedDistance
				|| (primaryDistance == alignedDistance && offset < alignedOffset)))
			{
				alignedBest = candidate;
				alignedDistance = primaryDistance;
				alignedOffset = offset;
			}

			float score = primaryDistance + offset;
			if (score < fallbackScore)
			{
				fallbackBest = candidate;
				fallbackScore = score;
			}
		}
		return alignedBest != null ? alignedBest : fallbackBest;
	}

    public void detachElement(CraftedElement element)
    {
		if (isSameOrDescendant(hoveredElement, element))
        {
			if (hoveredElement != null)
				hoveredElement.state.set(InteractionState.HOVERED, false);
            hoveredElement = null;
        }
		if (isSameOrDescendant(pressedElement, element))
        {
			if (pressedElement != null)
			{
				pressedElement.state.set(InteractionState.PRESSED, false);
				pressedElement.state.set(InteractionState.ARMED, false);
			}
            pressedElement = null;
            pressedButton = null;
        }
		if (isSameOrDescendant(focusedElement, element))
        {
			if (focusedElement != null)
				focusedElement.state.set(InteractionState.FOCUSED, false);
            focusedElement = null;
        }
    }

	private boolean isSameOrDescendant(CraftedElement candidate, CraftedElement ancestor)
	{
		return candidate != null && (candidate == ancestor || candidate.isDescendantOf(ancestor));
	}

	public void setFocus(CraftedElement newFocus, UIEvent source)
	{
		if (newFocus == focusedElement)
			return;
		if (newFocus != null && (!newFocus.isFocusable() || newFocus.state.isDisabled()))
			return;

		var previous = focusedElement;
		if (previous != null)
		{
			previous.state.set(InteractionState.FOCUSED, false);
			previous.handleFocusLost(FocusEvent.lost(previous, newFocus, source));
		}
		focusedElement = newFocus;
		if (newFocus != null)
		{
			newFocus.state.set(InteractionState.FOCUSED, true);
			newFocus.handleFocusGained(FocusEvent.gained(newFocus, previous, source));
			for (var ancestor = newFocus.getParent(); ancestor != null; ancestor = ancestor.getParent())
				ancestor.scrollIntoView(newFocus);
		}
	}

	private void moveFocus(boolean forward, UIEvent source)
	{
		var elements = focusableElements();
		if (elements.length == 0) { setFocus(null, source); return; }
		if (focusedElement == null)
		{
			setFocus(forward ? elements[0] : elements[elements.length - 1], source);
			return;
		}
		int index = -1;
		for (int i = 0; i < elements.length; i++)
			if (elements[i] == focusedElement) { index = i; break; }
		if (index == -1)
		{
			setFocus(forward ? elements[0] : elements[elements.length - 1], source);
			return;
		}
		setFocus(elements[(index + (forward ? 1 : elements.length - 1)) % elements.length], source);
	}

	public void handleMouseMoved(float x, float y)
	{
		pointerX = x;
		pointerY = y;
		hasPointerPosition = true;
		if(rootElement == null)
			return;
		var target = rootElement.findTopmostAt(x, y);
		if (target != hoveredElement)
		{
			if (hoveredElement != null)
			{
				hoveredElement.state.set(InteractionState.HOVERED, false);
				dispatchEnterExit(hoveredElement, MouseEvent.exit(hoveredElement, x, y));
			}
			hoveredElement = target;
			if (hoveredElement != null)
			{
				hoveredElement.state.set(InteractionState.HOVERED, true);
				dispatchEnterExit(hoveredElement, MouseEvent.enter(hoveredElement, x, y));
			}
		}
		if (pressedElement != null)
		{
			boolean over = pressedElement.contains(x, y);
			pressedElement.state.set(InteractionState.ARMED, over);
		}
		if(target != null)
		{
			dispatchMouseMove(target, x, y);
		}
		if (pressedElement != null && !isDescendantOf(target, pressedElement))
		{
			dispatchMouseMove(pressedElement, x, y);
		}
	}
	private void dispatchMouseMove(CraftedElement target, float x, float y)
	{
		var event = MouseEvent.move(target, x, y);
		var currentTarget = target;
		while (!event.isPropagationStopped())
		{
			event.setCurrentTarget(currentTarget);
			currentTarget.handleMouseMove(event);
			currentTarget = currentTarget.getParent();
			if (currentTarget == null)
				break;
		}
	}
	private boolean isDescendantOf(CraftedElement element, CraftedElement ancestor)
	{
		var current = element;
		while (current != null)
		{
			if (current == ancestor)
				return true;
			current = current.getParent();
		}
		return false;
	}
	private void dispatchEnterExit(CraftedElement target, MouseEvent event)
	{
		var currentTarget = target;
		while (!event.isPropagationStopped())
		{
			event.setCurrentTarget(currentTarget);
			if (event.type == MouseEvent.Type.ENTER)
				currentTarget.handleMouseEnter(event);
			else if (event.type == MouseEvent.Type.EXIT)
				currentTarget.handleMouseExit(event);
			currentTarget = currentTarget.getParent();
			if (currentTarget == null)
				break;
		}
	}
	public void handleMouseScrolled(float x, float y, float scrollX, float scrollY)
	{
		if(rootElement == null)
			return;
		var target = rootElement.findTopmostAt(x, y);
		if(target != null)
		{
			var event = MouseEvent.scroll(target, x, y, scrollX, scrollY);
			var currentTarget = target;
			while (!event.isPropagationStopped())
			{
				event.setCurrentTarget(currentTarget);
				currentTarget.handleMouseScroll(event);
				currentTarget = currentTarget.getParent();
				if (currentTarget == null)
					break;
			}
		}
	}
	public void handleMousePressed(float x, float y, MouseButton button)
	{
		if(rootElement == null)
			return;
		var target = rootElement.findTopmostAt(x, y);
		if(target != null)
		{
			pressedElement = target;
			pressedButton = button;
			target.state.set(InteractionState.PRESSED, true);
			target.state.set(InteractionState.ARMED, true);
			var event = MouseEvent.press(target, x, y, button);
			setFocus(target.isFocusable() ? target : null, event);
			var currentTarget = target;
			while(!event.isPropagationStopped())
			{
				event.setCurrentTarget(currentTarget);
				currentTarget.handleMousePress(event);
				currentTarget = currentTarget.getParent();
				if(currentTarget == null)
					break;
			}
		}
		else
		{
			pressedElement = null;
			pressedButton = null;
			setFocus(null, MouseEvent.press(null, x, y, button));
		}
	}
	public void handleMouseReleased(float x, float y, MouseButton button)
	{
		if(rootElement == null)
			return;
		if (pressedElement == null)
			return;
		if (button != pressedButton)
		{
			clearPressedState();
			return;
		}
		var target = pressedElement;
		boolean clicked = target.state.isArmed();
		target.state.set(InteractionState.PRESSED, false);
		target.state.set(InteractionState.ARMED, false);
		pressedElement = null;
		var event = MouseEvent.release(target, x, y, button);
		var currentTarget = target;
		while (!event.isPropagationStopped())
		{
			event.setCurrentTarget(currentTarget);
			currentTarget.handleMouseRelease(event);
			currentTarget = currentTarget.getParent();
			if (currentTarget == null)
				break;
		}
		if (clicked)
			target.handleClick(new ClickEvent(target, ClickEvent.Source.MOUSE, x, y, button));
	}
	private void clearPressedState()
	{
		if (pressedElement != null)
		{
			pressedElement.state.set(InteractionState.PRESSED, false);
			pressedElement.state.set(InteractionState.ARMED, false);
		}
		pressedElement = null;
		pressedButton = null;
	}

	public void handleCharTyped(char character, KeyModifiers modifiers)
	{
		if (rootElement == null)
			return;
		if (focusedElement != null)
		{
			var event = KeyEvent.type(focusedElement, 0, 0, character, modifiers);
			bubbleKey(event, KeyEvent.Type.TYPE);
		}
	}
	public void handleKeyPressed(int keyCode, int scanCode, KeyModifiers modifiers)
	{
		pressedKeys.add(keyCode);
		this.modifiers = modifiers;
		if (rootElement == null)
			return;
		if (focusedElement != null)
		{
			var event = KeyEvent.press(focusedElement, keyCode, scanCode, (char) 0, modifiers);
			bubbleKey(event, KeyEvent.Type.PRESS);
			if (event.isConsumed())
				return;
		}

		if (keyCode == ImportantKeys.TAB)
			moveFocus(!modifiers.shift(), KeyEvent.press(focusedElement, keyCode, scanCode, (char) 0, modifiers));
		else if(keyCode == ImportantKeys.UP)
			setFocus(directionalTarget(focusedElement, 0, -1), KeyEvent.press(focusedElement, keyCode, scanCode, (char) 0, modifiers));
		else if(keyCode == ImportantKeys.DOWN)
			setFocus(directionalTarget(focusedElement, 0, 1), KeyEvent.press(focusedElement, keyCode, scanCode, (char) 0, modifiers));
		else if(keyCode == ImportantKeys.LEFT)
			setFocus(directionalTarget(focusedElement, -1, 0), KeyEvent.press(focusedElement, keyCode, scanCode, (char) 0, modifiers));
		else if(keyCode == ImportantKeys.RIGHT)
			setFocus(directionalTarget(focusedElement, 1, 0), KeyEvent.press(focusedElement, keyCode, scanCode, (char) 0, modifiers));
		else if (focusedElement != null && (keyCode == ImportantKeys.ENTER || keyCode == ImportantKeys.SPACE))
			focusedElement.handleClick(new ClickEvent(focusedElement, ClickEvent.Source.KEYBOARD, 0, 0, null));
	}
	private void bubbleKey(KeyEvent event, KeyEvent.Type type)
	{
		var currentTarget = focusedElement;
		while (!event.isPropagationStopped())
		{
			event.setCurrentTarget(currentTarget);
			if (type == KeyEvent.Type.PRESS)
				currentTarget.handleKeyPress(event);
			else if (type == KeyEvent.Type.RELEASE)
				currentTarget.handleKeyRelease(event);
			else if (type == KeyEvent.Type.TYPE)
				currentTarget.handleCharTyped(event);
			currentTarget = currentTarget.getParent();
			if (currentTarget == null)
				break;
		}
	}
	public void handleKeyReleased(int keyCode, int scanCode, KeyModifiers modifiers)
	{
		pressedKeys.remove(keyCode);
		this.modifiers = modifiers;
		if(rootElement == null)
			return;
		if(focusedElement != null)
		{
			var event = KeyEvent.release(focusedElement, keyCode, scanCode, (char) 0, modifiers);
			bubbleKey(event, KeyEvent.Type.RELEASE);
		}
	}
}
