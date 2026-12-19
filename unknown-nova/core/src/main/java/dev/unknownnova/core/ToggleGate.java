package dev.unknownnova.core;

import java.util.Objects;

/** One explicit queued press per release. Context/rebind boundaries drain, never defer actions.
 * Platform adapters supply their own stable binding token; no keycodes, IO or game state here.
 */
public final class ToggleGate {
    private String binding;
    private boolean armed;
    public boolean tick(String key,boolean held,boolean pressed,boolean eligible){
        Objects.requireNonNull(key);
        if(!key.equals(binding)){binding=key;armed=!held;return false;}
        if(!eligible){armed=!held;return false;}
        if(!armed){if(!held)armed=true;return false;}
        if(!pressed)return false;
        armed=!held;return true;
    }
    public void reset(){binding=null;armed=false;}
}
