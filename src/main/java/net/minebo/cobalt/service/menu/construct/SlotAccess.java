package net.minebo.cobalt.service.menu.construct;

/** What players may do with a menu slot that isn't a button. */
public enum SlotAccess {
    /** Place and take items. */
    OPEN,
    /** Place items only, like a deposit or ingredient slot. */
    INPUT,
    /** Take items only, like a result or reward slot. The menu puts the items there. */
    OUTPUT;

    public boolean canPlace() {
        return this != OUTPUT;
    }

    public boolean canTake() {
        return this != INPUT;
    }
}
