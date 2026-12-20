package tpa.compatcontemporary;

import java.net.URI;

import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.ClickEvent.OpenUrl;
import net.minecraft.network.chat.ClickEvent.RunCommand;
import net.minecraft.network.chat.HoverEvent.ShowText;
import tpa.compat.Chat.Impl;

public final class GenerationChat implements Impl {
   public MutableComponent tooltip(MutableComponent component, Component tooltip) {
      return component.withStyle(style -> style.withHoverEvent(new ShowText(tooltip)));
   }

   public MutableComponent runCommand(MutableComponent component, String command) {
      return component.withStyle(style -> style.withClickEvent(new RunCommand(command)));
   }

   public MutableComponent openUrl(MutableComponent component, String url) {
      return component.withStyle(style -> style.withClickEvent(new OpenUrl(URI.create(url))));
   }
}
