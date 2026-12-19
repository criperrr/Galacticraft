/*
 * Copyright (c) 2019-2026 Team Galacticraft
 *
 * Permission is hereby granted, free of charge, to any person obtaining a copy
 * of this software and associated documentation files (the "Software"), to deal
 * in the Software without restriction, including without limitation the rights
 * to use, copy, modify, merge, publish, distribute, sublicense, and/or sell
 * copies of the Software, and to permit persons to whom the Software is
 * furnished to do so, subject to the following conditions:
 *
 * The above copyright notice and this permission notice shall be included in all
 * copies or substantial portions of the Software.
 *
 * THE SOFTWARE IS PROVIDED "AS IS", WITHOUT WARRANTY OF ANY KIND, EXPRESS OR
 * IMPLIED, INCLUDING BUT NOT LIMITED TO THE WARRANTIES OF MERCHANTABILITY,
 * FITNESS FOR A PARTICULAR PURPOSE AND NONINFRINGEMENT. IN NO EVENT SHALL THE
 * AUTHORS OR COPYRIGHT HOLDERS BE LIABLE FOR ANY CLAIM, DAMAGES OR OTHER
 * LIABILITY, WHETHER IN AN ACTION OF CONTRACT, TORT OR OTHERWISE, ARISING FROM,
 * OUT OF OR IN CONNECTION WITH THE SOFTWARE OR THE USE OR OTHER DEALINGS IN THE
 * SOFTWARE.
 */

package dev.galacticraft.api.sound;

import dev.galacticraft.api.APIConstants;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.sounds.SoundEvent;
import org.jetbrains.annotations.ApiStatus;

/**
 * Pure {@link ResourceKey} identifiers for core Galacticraft sound events.
 * Registration remains inside {@code dev.galacticraft.mod.content.GCSounds}.
 */
@ApiStatus.Experimental
public final class GCSoundKeys {
    public static final ResourceKey<SoundEvent> AIRLOCK_OPEN = key("block.airlock.open");
    public static final ResourceKey<SoundEvent> AIRLOCK_CLOSE = key("block.airlock.close");
    public static final ResourceKey<SoundEvent> PLAYER_OXYGEN_INTAKE = key("player.oxygen_intake");
    public static final ResourceKey<SoundEvent> ROCKET_LAUNCH = key("shuttle.shuttle");
    public static final ResourceKey<SoundEvent> AMBIENCE_SPACE = key("ambience.singleplayer");

    private GCSoundKeys() {
    }

    private static ResourceKey<SoundEvent> key(String path) {
        return ResourceKey.create(Registries.SOUND_EVENT, APIConstants.id(path));
    }
}
