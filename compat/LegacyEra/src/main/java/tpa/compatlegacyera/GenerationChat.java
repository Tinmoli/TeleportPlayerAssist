package tpa.compatlegacyera;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.HoverEvent;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;

import tpa.compat.Chat.Impl;

/** 1.20.1 chat: hover and click events are concrete classes on Style. */
public final class GenerationChat implements Impl {

    @Override
    public MutableComponent tooltip(MutableComponent component, Component tooltip) {
        return component.withStyle(
                style -> style.withHoverEvent(new HoverEvent(HoverEvent.Action.SHOW_TEXT, tooltip)));
    }

    @Override
    public MutableComponent runCommand(MutableComponent component, String command) {
        return component.withStyle(
                style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.RUN_COMMAND, command)));
    }

    @Override
    public MutableComponent openUrl(MutableComponent component, String url) {
        return component.withStyle(
                style -> style.withClickEvent(new ClickEvent(ClickEvent.Action.OPEN_URL, url)));
    }
}
