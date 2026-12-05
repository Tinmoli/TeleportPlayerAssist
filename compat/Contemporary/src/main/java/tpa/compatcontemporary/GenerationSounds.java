package tpa.compatcontemporary;

import net.minecraft.sounds.SoundEvent;
import tpa.compat.Sounds.Impl;

public final class GenerationSounds implements Impl {
   public SoundEvent variableRange(SoundEvent event) {
      return SoundEvent.createVariableRangeEvent(event.location());
   }
}
