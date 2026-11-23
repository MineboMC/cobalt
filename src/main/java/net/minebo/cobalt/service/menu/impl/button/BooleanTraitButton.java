package net.minebo.cobalt.service.menu.impl.button;

import com.google.common.base.Preconditions;
import net.minebo.cobalt.service.menu.construct.Button;
import net.minebo.cobalt.util.Coloring;
import org.bukkit.Material;
import org.bukkit.entity.Player;

import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Function;

/**
 * A button that toggles a boolean trait on an object
 * @param <T> The type of object this button modifies
 */
public class BooleanTraitButton<T> extends Button {

    private final T object;
    private final String traitName;
    private final BiConsumer<T, Boolean> setter;
    private final Function<T, Boolean> getter;
    private final Consumer<T> saveCallback;

    public BooleanTraitButton(T object, String traitName, BiConsumer<T, Boolean> setter, Function<T, Boolean> getter, Consumer<T> saveCallback) {
        this.object = Preconditions.checkNotNull(object, "object");
        this.traitName = Preconditions.checkNotNull(traitName, "traitName");
        this.setter = Preconditions.checkNotNull(setter, "setter");
        this.getter = Preconditions.checkNotNull(getter, "getter");
        this.saveCallback = Preconditions.checkNotNull(saveCallback, "saveCallback");

        setName(() -> (enabled() ? "<green>" : "<red>") + "<bold>" + traitName);
        setMaterial(() -> enabled() ? Material.GREEN_WOOL : Material.RED_WOOL);
        setLines(() -> List.of(
                "",
                "<gray>Status: " + (enabled() ? "<green>Enabled" : "<red>Disabled"),
                "",
                "<yellow>Click to " + (enabled() ? "disable" : "enable")
        ));

        onClick(this::handleClick);
    }

    private boolean enabled() {
        return getter.apply(object);
    }

    private void handleClick(Player player) {
        boolean currentValue = getter.apply(object);
        boolean newValue = !currentValue;

        setter.accept(object, newValue);
        saveCallback.accept(object);

        String status = newValue ? "<green>enabled" : "<red>disabled";
        player.sendMessage(Coloring.translateColors("<yellow>" + traitName + " has been " + status + "<yellow>."));
    }
}